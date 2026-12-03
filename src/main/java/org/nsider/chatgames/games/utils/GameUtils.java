package org.nsider.chatgames.games.utils;

import com.cryptomorin.xseries.XMaterial;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Game utilities.
 */
public class GameUtils {

    private final ChatGames plugin;

    public GameUtils(ChatGames instance) {
        this.plugin = instance;
    }

    /**
     * Gives a winner the rewards rewards.yml lists for the game. Called from the chat thread:
     * the work moves to the global thread at once, and each action then runs where Folia
     * allows it (see {@code RewardManager#executeCommand}).
     *
     * @param game   The game's config key, e.g. "unscramble".
     * @param player The player to reward.
     * @param place  The player's place, 1 for first.
     */
    public void giveRewards(String game, Player player, int place) {
        if (player == null) {
            return;
        }

        plugin.getScheduler().global(() -> processRewards(plugin.getRewardManager().winnerRewards(game, player), player));
    }

    private void processRewards(List<String> rewards, Player player) {
        for (String reward : rewards) {
            processReward(player, reward);
        }
    }

    private void processReward(Player player, String reward) {
        String[] parts = reward.split(" ");

        if (isGiveCommand(parts, player.getName())) {
            giveItemReward(player, parts);
        } else {
            plugin.getRewardManager().executeCommand(reward, player);
        }
    }

    /**
     * @return true only for "[consolecmd] give <winner> <item> [amount]" lines, where the target
     *         is %player% or the winner's name; every other line runs through executeCommand
     */
    static boolean isGiveCommand(String[] parts, String winnerName) {
        return parts.length >= 4
                && parts[0].equals("[consolecmd]")
                && parts[1].equalsIgnoreCase("give")
                && (parts[2].equals("%player%") || parts[2].equalsIgnoreCase(winnerName));
    }

    /**
     * Gives the item of a "[consolecmd] give <player> <item> [amount]" reward. Item names may be
     * legacy or modern (XSeries maps them to this server's version). Whatever doesn't fit in
     * the inventory drops at the player's feet.
     */
    private void giveItemReward(Player player, String[] parts) {
        Optional<XMaterial> material = XMaterial.matchXMaterial(parts[3]);
        ItemStack item = material.isPresent() ? material.get().parseItem() : null;
        if (item == null) {
            plugin.getLogger().warning("Unknown item in a reward: " + parts[3]);
            return;
        }
        int amount = 1;
        if (parts.length > 4) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[4]));
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Invalid amount in a reward: " + parts[4]);
            }
        }
        item.setAmount(amount);
        // Inventories belong to the player's region on Folia
        plugin.getScheduler().onPlayer(player, () -> {
            // Fills part-used stacks as well as empty slots; only what is left over is dropped
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
            if (leftover.isEmpty()) return;
            for (ItemStack rest : leftover.values()) {
                // One dropped item can't hold more than a stack: modern servers fail to save it
                for (int part : splitAmounts(rest.getAmount(), rest.getMaxStackSize())) {
                    ItemStack piece = rest.clone();
                    piece.setAmount(part);
                    player.getWorld().dropItemNaturally(player.getLocation(), piece);
                }
            }
            String full = ConfigManager.getMessagesConfig().getString("inventory_full");
            if (full != null) MessageUtils.sendMessage(player, full);
        });
    }

    /**
     * Splits an amount into stacks of at most maxStack.
     */
    static List<Integer> splitAmounts(int total, int maxStack) {
        int size = Math.max(1, maxStack);
        List<Integer> parts = new ArrayList<>();
        for (int left = total; left > 0; left -= size) parts.add(Math.min(left, size));
        return parts;
    }
}
