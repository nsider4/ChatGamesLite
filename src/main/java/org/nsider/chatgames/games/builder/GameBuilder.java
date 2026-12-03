package org.nsider.chatgames.games.builder;

import org.bukkit.configuration.ConfigurationSection;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.games.Game;
import org.nsider.chatgames.games.manager.GameConfigManager;
import org.nsider.chatgames.games.manager.GameManager;
import org.nsider.chatgames.games.round.GameSettings;
import org.nsider.chatgames.games.round.Round;
import org.nsider.chatgames.games.round.RoundContext;
import org.nsider.chatgames.games.round.RoundGenerator;
import org.nsider.chatgames.games.round.RoundGenerators;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.util.logging.Level;

/**
 * Starts chat games:
 * <ol>
 *   <li>generate the round (nothing is shown yet, so a broken word list costs nothing)</li>
 *   <li>end the round still running, if any, with no winner, and reserve the game slot</li>
 *   <li>announce it and open it for answers</li>
 *   <li>schedule the time limit, the hint and the countdown</li>
 * </ol>
 * Runs on the main thread (the global region on Folia).
 */
public class GameBuilder {

    private final ChatGames plugin;

    public GameBuilder(ChatGames instance) {
        this.plugin = instance;
    }

    /**
     * @param args optional values for the round, e.g. the word to use
     * @return true if the game started
     */
    public boolean start(@Nonnull GameType type, @Nonnull String... args) {
        ConfigurationSection section = GameConfigManager.section(ConfigManager.getGames(), type);
        Round round = generate(type, section, args);
        if (round == null) return false;
        GameSettings settings = plugin.getGameConfigManager().settings(type);
        GameManager manager = plugin.getGameManager();
        // A new round replaces the old one; a round that failed to generate (above) never gets here
        manager.stopCurrent();
        if (!manager.tryBegin()) return false;

        try {
            manager.getAnnouncer().announceStart(round, settings);
            open(round, settings);
        } catch (RuntimeException e) {
            // Free the slot, or no game could ever start again
            manager.endGame();
            throw e;
        }
        return true;
    }

    /**
     * Builds a round without starting it.
     *
     * @return null (and a console warning) if the settings or word lists can't make one
     */
    @Nullable
    public Round generate(@Nonnull GameType type, @Nullable ConfigurationSection settings, @Nonnull String[] args) {
        RoundGenerator generator = RoundGenerators.get(type);
        if (generator == null) return null;
        RoundContext context = new RoundContext(
                settings,
                ConfigManager.getWords(),
                GameConfigManager.section(ConfigManager.getMessagesConfig(), type),
                plugin.getRandom());
        try {
            return generator.generate(context, args);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not start " + type.getConfigKey() + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Lite shows one hint at most, and only when the game's hints are on.
     *
     * @return the tick (after the round opens) to show the round's first hint, or -1 for no hint
     */
    public static long hintDelayTicks(@Nonnull Round round, @Nonnull GameSettings settings) {
        if (!settings.isHintsEnabled()) return -1;
        long[] delays = settings.hintDelaysTicks(round.getHints().size());
        return delays.length == 0 ? -1 : delays[0];
    }

    private void open(Round round, GameSettings settings) {
        GameManager manager = plugin.getGameManager();
        Game game = new Game(round, settings);
        manager.activate(game);

        manager.addTask(plugin.getScheduler().globalLater(() -> manager.conclude(game), settings.getTimeSeconds() * 20L));

        long hintDelay = hintDelayTicks(round, settings);
        if (hintDelay >= 0) {
            String hint = round.getHints().get(0);
            manager.addTask(plugin.getScheduler().globalLater(() -> {
                if (!game.isFinished()) manager.getAnnouncer().announceHint(game, round, settings, hint);
            }, hintDelay));
        }

        if (settings.isCountdownEnabled()) {
            int window = settings.getCountdownLastSeconds();
            manager.addTask(plugin.getScheduler().globalTimer(() -> {
                if (game.isFinished()) return;
                int left = (int) Math.ceil(settings.getTimeSeconds() - game.getElapsedSeconds());
                if (left > 0 && (window == 0 || left <= window)) {
                    manager.getAnnouncer().showCountdown(game, round, left);
                }
            }, 1L, 20L));
        }
    }
}
