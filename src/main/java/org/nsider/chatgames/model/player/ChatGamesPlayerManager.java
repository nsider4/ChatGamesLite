package org.nsider.chatgames.model.player;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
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
}
