package org.nsider.chatgames.games.utils;

import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;

/**
 * Game utilities.
 */
public class GameUtils {

    private final ChatGames plugin;

    public GameUtils(ChatGames instance) {
        this.plugin = instance;
    }

    /**
     * Gives a winner the rewards rewards.yml lists for the game.
     *
     * <p>TODO(Task 6): implement. Called from the chat thread, so the implementation must hand
     * the work to {@code plugin.getScheduler().global(..)} itself, as Premium's does.</p>
     *
     * @param game   The game's config key, e.g. "unscramble".
     * @param player The player to reward.
     * @param place  The player's place, 1 for first.
     */
    public void giveRewards(String game, Player player, int place) {
        // Intentionally empty until Task 6
    }
}
