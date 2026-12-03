package org.nsider.chatgames.games.manager;

import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.PlayerResult;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.games.Game;
import org.nsider.chatgames.games.round.AnswerChecker;
import org.nsider.chatgames.games.round.GameSettings;
import org.nsider.chatgames.games.round.Round;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.messages.MessageUtils;

/**
 * Checks answers and pays out wins. Chat arrives on async threads (and on Folia,
 * clicks arrive on region threads), so everything here is thread-safe: the place is
 * claimed atomically and the end of the game is handed to the main/global thread.
 */
public final class AnswerHandler {

    private final ChatGames plugin;

    AnswerHandler(ChatGames plugin) {
        this.plugin = plugin;
    }

    /**
     * Handles a chat message.
     *
     * @return true if the message gives the answer away: it won, was the answer with the wrong
     *         capitals, or repeated an answer that already won (the caller may then hide it)
     */
    public boolean onChat(@Nonnull Player player, @Nonnull String message) {
        Game game = plugin.getGameManager().getGame();
        Round round = game == null ? null : game.getRound();
        // A clickable key is only reachable by clicking, never by typing
        if (round == null || round.isClickAnswer(round.getMainAnswer())) return false;
        return submit(player, game, message);
    }

    /**
     * Handles {@code /chatgames <key>} sent by clicking the Clickable game's text.
     *
     * @return true if the argument was the current key (whether or not it still won)
     */
    public boolean onClick(@Nonnull Player player, @Nonnull String key) {
        Game game = plugin.getGameManager().getGame();
        Round round = game == null ? null : game.getRound();
        if (round == null || !round.isClickAnswer(key)) return false;
        submit(player, game, key);
        return true;
    }

    private boolean submit(Player player, Game game, String message) {
        Round round = game.getRound();
        GameSettings settings = game.getSettings();
        if (round == null || settings == null || game.isFinished()) return false;
        if (game.hasResult(player.getUniqueId())) {
            // Said again by the winner while the win is being announced
            return AnswerChecker.check(round, message, settings.isCaseSensitive()) != AnswerChecker.Result.WRONG;
        }
        GameManager manager = plugin.getGameManager();
        if (!manager.gamesIsToggled(player) || !manager.worldEnabled(player)) return false;

        AnswerChecker.Result result = AnswerChecker.check(round, message, settings.isCaseSensitive());
        if (result == AnswerChecker.Result.WRONG_CASE) {
            MessageUtils.sendMessage(player, ConfigManager.getMessages().get(MessageKey.WRONG_CASE));
            GameSoundManager.playGameSound(player, "wrong-case");
            // Only the capitals are off, so showing it would tell everyone else the answer
            return true;
        }
        if (result != AnswerChecker.Result.CORRECT) return false;

        PlayerResult placed = game.claimPlace(player.getUniqueId());
        if (placed == null) return false; // the place was taken a moment earlier

        manager.awardPoints(player, settings.getPoints());
        plugin.getGameUtils().giveRewards(game.getGameConfigName(), player, placed.getPlace());
        if (game.isFull()) {
            plugin.getScheduler().global(() -> manager.conclude(game));
        }
        return true;
    }
}
