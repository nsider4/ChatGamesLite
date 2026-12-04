package org.nsider.chatgames.model.player;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.nsider.chatgames.placeholders.LeaderboardSnapshot;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Keeps online players' data in memory and moves it to and from the database.
 *
 * <p>Game code reads and changes {@link ChatGamesPlayer} objects only; it never
 * waits on the database. All database work for players runs on one dedicated
 * thread, in submission order. That ordering is what makes a quick
 * leave-and-rejoin safe: the save from the quit always finishes before the load
 * from the join starts.</p>
 */
public final class ChatGamesPlayerManager {

    private static final Map<UUID, ChatGamesPlayer> cache = new ConcurrentHashMap<>();
    // Who is online as far as join/quit have told us; Bukkit's own player list isn't safe to read off the main thread
    private static final Set<UUID> online = ConcurrentHashMap.newKeySet();
    private static Logger logger;
    private static PlayerRepository repository;
    private static ExecutorService io;

    private ChatGamesPlayerManager() {}

    public static void initialize(@Nonnull Logger pluginLogger, @Nonnull PlayerRepository playerRepository) {
        logger = pluginLogger;
        repository = playerRepository;
        io = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ChatGames-PlayerData");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * @return the player's data, or null if they are offline or still loading
     */
    @Nullable
    public static ChatGamesPlayer get(UUID uuid) {
        return cache.get(uuid);
    }

    /**
     * @return true if the player's data is in memory (they are online and it has loaded)
     */
    public static boolean isLoaded(UUID uuid) {
        return cache.containsKey(uuid);
    }

    /**
     * Loads a player who just joined. Their data appears in {@link #get} a moment later.
     */
    public static void load(@Nonnull OfflinePlayer player) {
        load(player.getUniqueId());
    }

    static void load(@Nonnull UUID uuid) {
        online.add(uuid);
        execute(() -> {
            try {
                ChatGamesPlayer data = repository.load(uuid);
                // They may have left while this was loading; their quit already ran, so don't cache them
                if (!online.contains(uuid)) return;
                cache.put(uuid, data);
                // A quit landing between the check and the put found nothing to unload: undo it here
                if (!online.contains(uuid) && cache.remove(uuid, data)) {
                    save(data);
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Could not load ChatGames data for " + uuid, e);
            }
        });
    }

    /**
     * Loads everyone already online, for when the plugin is enabled or reloaded mid-game.
     */
    public static void loadOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            load(player);
        }
    }

    /**
     * Saves and forgets a player who left.
     */
    public static void unload(@Nonnull OfflinePlayer player) {
        unload(player.getUniqueId());
    }

    static void unload(@Nonnull UUID uuid) {
        online.remove(uuid);
        ChatGamesPlayer data = cache.remove(uuid);
        if (data != null) {
            save(data);
        }
    }

    /**
     * Queues a save of the player's current values.
     */
    public static void save(@Nonnull ChatGamesPlayer data) {
        ChatGamesPlayer.Snapshot snapshot = data.snapshot();
        execute(() -> {
            try {
                repository.save(snapshot);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Could not save ChatGames data for " + data.getUuid(), e);
            }
        });
    }

    /**
     * Saves every cached player in the background. Used by the periodic autosave.
     */
    public static void saveAll() {
        for (ChatGamesPlayer data : cache.values()) {
            save(data);
        }
    }

    /**
     * Saves everyone, waits for every queued save to finish and stops the data thread.
     * Only for shutdown.
     */
    public static void shutdown() {
        if (io == null) return;
        saveAll();
        cache.clear();
        online.clear();
        io.shutdown();
        try {
            if (!io.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.severe("Timed out saving player data; some recent changes may be lost.");
                io.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        io = null;
    }

    /**
     * Runs a task on the player-data thread after every save and load queued so far, e.g. a
     * leaderboard query that must see the latest points.
     */
    public static void runAfterSaves(@Nonnull Runnable task) {
        execute(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "A ChatGames data task failed", e);
            }
        });
    }

    /** Queues work on the data thread; once shut down there is nothing to do it with, so it is dropped. */
    private static void execute(Runnable task) {
        ExecutorService executor = io;
        if (executor == null) return;
        try {
            executor.execute(task);
        } catch (RejectedExecutionException e) {
            // Shutting down: the final save has already been queued
        }
    }

    /** How long startup waits for the 1.2.1 points; ten thousand players take about a second. */
    private static final long MIGRATED_POINTS_WAIT_MINUTES = 10;

    /**
     * Writes the players the 1.2.1 upgrade staged in migrated-points.yml, on the
     * player-data thread, and waits for it: it runs once at startup, before any player loads, so no
     * cached copy can overwrite them.
     *
     * @return false if they couldn't be written; nothing was changed and the file is kept, and the
     *         caller must not start the games (points won meanwhile would be overwritten on the next try)
     */
    public static boolean applyMigratedPoints(@Nonnull File file) {
        return applyMigratedPoints(file, MIGRATED_POINTS_WAIT_MINUTES, TimeUnit.MINUTES);
    }

    static boolean applyMigratedPoints(@Nonnull File file, long wait, @Nonnull TimeUnit unit) {
        CompletableFuture<Boolean> done = new CompletableFuture<>();
        // Set when the wait runs out: the write then rolls back instead of running on after the plugin is off
        AtomicBoolean stop = new AtomicBoolean();
        execute(() -> {
            if (!file.isFile()) {
                done.complete(true);
                return;
            }
            try {
                int written = MigratedPoints.apply(file, repository, stop::get);
                logger.info("Moved the ChatGames 1.2.1 points of " + written + " players into the database.");
                done.complete(true);
            } catch (IOException | SQLException | RuntimeException e) {
                if (!stop.get()) {
                    logger.log(Level.SEVERE, "Could not move the ChatGames 1.2.1 points in " + file.getPath() + " into the database."
                            + " Nothing was changed and the file is kept, so the next start tries again.", e);
                }
                done.complete(false);
            }
        });
        try {
            return done.get(wait, unit);
        } catch (InterruptedException e) {
            stop.set(true);
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException e) {
            stop.set(true);
            logger.severe("Moving the ChatGames 1.2.1 points in " + file.getPath() + " into the database took longer than "
                    + wait + " " + unit.toString().toLowerCase(Locale.ROOT) + ", so it was stopped and undone: nothing was"
                    + " changed and the file is kept. Restart the server to try again.");
            return false;
        }
    }

    /**
     * Gives a player who just joined the 1.2.1 points waiting for their name, if any. Runs after
     * their join load, on the player-data thread.
     *
     * @param pending read on that thread, since it may still be loading when they join
     */
    public static void givePendingPoints(@Nonnull Supplier<PendingPoints> pending, @Nonnull String name, @Nonnull UUID uuid) {
        execute(() -> {
            PendingPoints waiting = pending.get();
            if (waiting == null || waiting.isEmpty()) return;
            Integer points = waiting.applyOnJoin(name, uuid);
            if (points == null) return;
            // Queued again rather than run here: if they already left, the save from their quit is
            // queued behind this task and would overwrite points added to the stored row now
            execute(() -> {
                try {
                    ChatGamesPlayer data = cache.get(uuid);
                    if (data == null) data = repository.load(uuid);
                    data.addPoints(points);
                    repository.save(data.snapshot());
                    logger.info("Gave " + name + " their " + points + " points from ChatGames 1.2.1.");
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Could not give " + name + " (" + uuid + ") their " + points
                            + " points from ChatGames 1.2.1; they are no longer pending, so add them by hand.", e);
                }
            });
        });
    }

    /**
     * Changes a player who may be offline: the change is applied to their cached
     * data if online (saved by the next autosave or on quit), otherwise loaded, changed and saved straight back.
     * Never blocks the caller.
     */
    public static void modify(@Nonnull UUID uuid, @Nonnull Consumer<ChatGamesPlayer> change) {
        ChatGamesPlayer cached = cache.get(uuid);
        if (cached != null) {
            change.accept(cached);
            return;
        }
        execute(() -> {
            try {
                // Their join load may have finished while this waited in the queue; changing a second
                // copy would be overwritten by the cached one's next save
                ChatGamesPlayer nowCached = cache.get(uuid);
                if (nowCached != null) {
                    change.accept(nowCached);
                    return;
                }
                ChatGamesPlayer data = repository.load(uuid);
                change.accept(data);
                repository.save(data.snapshot());
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Could not update ChatGames data for " + uuid, e);
            }
        });
    }

    /**
     * Reads a player who may be offline, from the cache if they are online.
     * The callback runs on the player-data thread (or the caller's, for a cached player), with null if loading failed.
     */
    public static void loadOffline(@Nonnull UUID uuid, @Nonnull Consumer<ChatGamesPlayer> callback) {
        ChatGamesPlayer cached = cache.get(uuid);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        execute(() -> {
            ChatGamesPlayer data = null;
            try {
                data = repository.load(uuid);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Could not load ChatGames data for " + uuid, e);
            }
            callback.accept(data);
        });
    }

    /**
     * Reads the points leaderboard after the saves of everyone online, so it includes their latest points.
     * Runs on the player-data thread; the callback runs there too, with null if the database could not be read.
     *
     * @param names looks up a player's name; called only for the top of the board
     */
    public static void readLeaderboard(@Nonnull Function<UUID, String> names, @Nonnull Consumer<LeaderboardSnapshot> callback) {
        saveAll();
        execute(() -> {
            LeaderboardSnapshot snapshot = null;
            try {
                snapshot = repository.readLeaderboards(names);
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "Could not read the ChatGames leaderboard", e);
            }
            callback.accept(snapshot);
        });
    }
}
