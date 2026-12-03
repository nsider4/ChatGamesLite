package org.nsider.chatgames.tasks;

import lombok.Getter;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;
import org.nsider.chatgames.utils.management.ChatGamesScheduler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;

/**
 * The automatic game rotation: waits time_minutes, then starts a random enabled game if
 * enough players are online and nothing else is running. Every enabled game is equally
 * likely, and the same game never runs twice in a row unless it is the only one enabled.
 */
public class MainTask {

    @Nonnull
    private final ChatGames plugin;
    /** Replaced as a whole on reload, never changed in place, so readers on other threads see a full list. */
    @Getter
    private volatile List<GameType> enabledGames = Collections.emptyList();
    @Getter
    private volatile boolean taskEnabled;
    @Getter
    private volatile ChatGamesScheduler.Task task;

    /** When the next scheduled round runs, in epoch millis; read by placeholders on any thread. */
    private volatile long nextRoundAt;
    /** Set and read on the main/global thread only. */
    private GameType lastGame;

    public MainTask(@Nonnull ChatGames instance) {
        this.plugin = instance;
        reloadEnabledGames();
    }

    /**
     * Enables the rotation. Does nothing when time_minutes is -1 (or 0): games then only
     * start by command.
     */
    public void enable() {
        ChatGamesScheduler.cancel(task);
        if (ConfigValue.getInt(ConfigPaths.TIME_MINUTES) <= 0) {
            taskEnabled = false;
            return;
        }
        taskEnabled = true;
        scheduleNext();
    }

    private void scheduleNext() {
        long delayTicks = plugin.getGameConfigManager().getNextGameDelay();
        nextRoundAt = System.currentTimeMillis() + delayTicks * 50L;
        task = plugin.getScheduler().globalLater(() -> {
            if (!taskEnabled) return;
            try {
                doTask();
            } catch (RuntimeException e) {
                // One broken game must not stop the rotation for good
                plugin.getLogger().log(Level.SEVERE, "A game failed to start; the rotation continues with the next one.", e);
            } finally {
                // Turned off while the round ran: don't start a new chain
                if (taskEnabled) scheduleNext();
            }
        }, delayTicks);
    }

    /** @return whole seconds until the rotation's next round, or -1 if the rotation is off */
    public long getSecondsUntilNextGame() {
        if (!taskEnabled) return -1;
        return Math.max(0, (nextRoundAt - System.currentTimeMillis() + 999) / 1000);
    }

    /** Cancels the currently scheduled task. */
    public void cancel() {
        ChatGamesScheduler.cancel(task);
        taskEnabled = false;
    }

    /** Restarts the rotation by canceling and enabling it again. */
    public void restart() {
        cancel();
        enable();
    }

    /** Reloads the enabled games: every game enabled in games.yml. */
    public void reloadEnabledGames() {
        List<GameType> games = new ArrayList<>();
        for (GameType type : GameType.values()) {
            if (plugin.getGameConfigManager().settings(type).isEnabled()) games.add(type);
        }
        enabledGames = Collections.unmodifiableList(games);
    }

    /** Performs one round on the main thread (global region on Folia): starts a game if conditions are met. */
    private void doTask() {
        // A game started by command, or a long game, may still be running: skip this round
        if (plugin.getGameManager().isInGame() || !checkEnoughPlayers()) return;
        GameType type = pickNext();
        if (type != null && plugin.getGameManager().startGame(type)) {
            lastGame = type;
        }
    }

    /**
     * Picks the next game the way the rotation does, without starting it.
     *
     * @return null if no game is enabled
     */
    @Nullable
    public GameType pickNext() {
        return pickGame(enabledGames, lastGame, plugin.getRandom());
    }

    /** @return true if the number of players online meets min_players_online */
    public boolean checkEnoughPlayers() {
        int minPlayers = ConfigValue.getInt(ConfigPaths.MIN_PLAYERS);
        return plugin.getGameManager().getGamePlayerManager().checkMinimumPlayersOnline(minPlayers);
    }

    /**
     * Picks a game at random, never the previous game twice in a row unless it is the only one.
     *
     * @return null if the list is empty
     */
    @Nullable
    static GameType pickGame(@Nonnull List<GameType> games, @Nullable GameType previous, @Nonnull Random random) {
        List<GameType> candidates = new ArrayList<>(games);
        if (candidates.size() > 1) candidates.remove(previous);
        if (candidates.isEmpty()) return null;
        return candidates.get(random.nextInt(candidates.size()));
    }
}
