package org.nsider.chatgames.games.manager;

import lombok.Getter;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.games.Game;
import org.nsider.chatgames.games.builder.GameBuilder;
import org.nsider.chatgames.model.player.ChatGamesPlayer;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;
import org.nsider.chatgames.utils.management.ChatGamesScheduler;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns the running chat game and its scheduled tasks (time limit, hint, countdown).
 *
 * <p>Only one chat game runs at a time. A game goes through: {@link #tryBegin()} reserves the
 * slot, {@link #activate(Game)} opens it for answers, {@link #conclude(Game)} announces the
 * result, and {@link #endGame()} frees the slot. Everything except answering runs on the
 * main/global thread.</p>
 */
public class GameManager {

    private final ChatGames plugin;
    @Getter private final GamePlayerManager gamePlayerManager;
    @Getter private final RoundAnnouncer announcer;
    @Getter private final AnswerHandler answerHandler;
    private final GameBuilder builder;

    /** Set on the main/global thread, read by async chat threads. Null while no game takes answers. */
    @Getter @Nullable private volatile Game game;
    private final List<ChatGamesScheduler.Task> roundTasks = new ArrayList<>();
    private volatile boolean inGame;
    @Nullable private volatile GameType lastStarted;

    public GameManager(ChatGames plugin) {
        this.plugin = plugin;
        this.gamePlayerManager = new GamePlayerManager();
        this.announcer = new RoundAnnouncer(plugin);
        this.answerHandler = new AnswerHandler(plugin);
        this.builder = new GameBuilder(plugin);
        GameSoundManager.initialize(plugin);
    }

    /**
     * Starts a chat game now. A round that is still running ends first, with no winner; if the
     * new round can't be generated, the running one carries on.
     *
     * @param args optional values for the round, e.g. the word to use
     * @return false if the game can't be generated
     */
    public boolean startGame(@Nonnull GameType type, @Nonnull String... args) {
        boolean started = builder.start(type, args);
        if (started) lastStarted = type;
        return started;
    }

    /** @return the game running now, or null */
    @Nullable
    public GameType getCurrentGame() {
        return inGame ? lastStarted : null;
    }

    public boolean isInGame() {
        return inGame;
    }

    /**
     * Reserves the game slot.
     *
     * @return false if a game is already running
     */
    public synchronized boolean tryBegin() {
        if (inGame) return false;
        inGame = true;
        return true;
    }

    /** Opens the game for answers. */
    public synchronized void activate(@Nonnull Game game) {
        this.game = game;
    }

    public synchronized void addTask(@Nonnull ChatGamesScheduler.Task task) {
        roundTasks.add(task);
    }

    /**
     * Announces the result and ends the game. Called on the main/global thread by the
     * winner and by the time limit; whichever comes second does nothing.
     */
    public void conclude(@Nonnull Game game) {
        if (!game.finish()) return;
        cancelRoundTasks();
        if (game.hasWinners()) {
            announcer.announceWinners(game);
        } else {
            announcer.announceTimeExpired(game);
        }
        if (this.game == game) {
            endGame();
        }
    }

    /** Stops the running chat game, if any, without announcing anything, and frees the slot. */
    public void endGame() {
        Game current = this.game;
        if (current != null) current.finish();
        cancelRoundTasks();
        synchronized (this) {
            this.game = null;
            inGame = false;
        }
    }

    /**
     * Ends the running chat game with no winner and no announcement. Main/global thread only.
     *
     * @return false if nothing was running
     */
    public boolean stopCurrent() {
        if (!inGame) return false;
        endGame();
        return true;
    }

    private synchronized void cancelRoundTasks() {
        for (ChatGamesScheduler.Task task : roundTasks) {
            ChatGamesScheduler.cancel(task);
        }
        roundTasks.clear();
    }

    /** @return true if the player takes part in games: allowed to play, and has not toggled them off */
    public boolean gamesIsToggled(Player player) {
        if (ConfigValue.getBoolean(ConfigPaths.REQUIRE_PERMISSION_TO_PLAY) && !player.hasPermission(PermissionKey.PLAY.getPermission())) {
            return false;
        }
        // Data still loading (a moment after joining): the default is on
        ChatGamesPlayer data = ChatGamesPlayerManager.get(player.getUniqueId());
        return data == null || data.isToggled();
    }

    /** @return true if the player hears game sounds */
    public boolean soundEnabled(Player player) {
        ChatGamesPlayer data = ChatGamesPlayerManager.get(player.getUniqueId());
        return data == null || data.isSoundEnabled();
    }

    /** Gives a winner points. Called from the chat thread. */
    public void awardPoints(Player player, int points) {
        // Applied in memory for online players; the save happens on the player-data thread
        ChatGamesPlayerManager.modify(player.getUniqueId(), data -> data.addPoints(points));
    }

    public boolean worldEnabled(Player player) {
        for (String world : plugin.getGameConfigManager().getDisabledWorlds()) {
            if (world.equalsIgnoreCase(player.getWorld().getName())) {
                return false;
            }
        }
        return true;
    }
}
