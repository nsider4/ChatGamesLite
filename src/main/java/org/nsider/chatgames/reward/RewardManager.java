package org.nsider.chatgames.reward;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.gameplay.CommandUtils;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Reads the winner's rewards from rewards.yml (see {@link RewardSelector} for how they are
 * picked) and runs reward commands. Lite has one winner per round, so only
 * {@code <game>.rewards.1} is read.
 */
public class RewardManager {

    private final ChatGames plugin;

    public RewardManager(ChatGames instance) {
        this.plugin = instance;
    }

    /**
     * @param game the game's config key
     * @return the commands the winner gets, chances and permissions already applied
     */
    @Nonnull
    public List<String> winnerRewards(@Nonnull String game, @Nonnull Player player) {
        int online = plugin.getGameManager().getGamePlayerManager().getOnlinePlayers();
        return winnerRewards(ConfigManager.getRewards(), game, online, player::hasPermission, plugin.getRandom(),
                line -> plugin.getLogger().severe("Invalid chance in a " + game + " reward: " + line));
    }

    /** The selection without the plugin, so tests can run it on a plain yml. */
    @Nonnull
    static List<String> winnerRewards(@Nonnull ConfigurationSection file, @Nonnull String game, int online,
                                      @Nonnull Predicate<String> hasPermission, @Nonnull Random random,
                                      @Nonnull Consumer<String> invalid) {
        ConfigurationSection rewards = file.getConfigurationSection(game + ".rewards.1");
        if (rewards == null) return Collections.emptyList();
        return RewardSelector.select(rewards, null, online, hasPermission, random, invalid);
    }

    /**
     * Runs one reward command for the winner. Folia runs console commands only on the global
     * thread and a player's commands only on that player's thread, so each goes to its own;
     * outside Folia both are the main thread and run straight away.
     */
    public void executeCommand(@Nonnull String command, @Nonnull Player player) {
        String cmd = command.replace("%player%", player.getName());

        if (cmd.startsWith("[playercmd]")) {
            plugin.getScheduler().onPlayer(player, () -> Bukkit.dispatchCommand(player, strip(cmd, "[playercmd]")));
        } else if (cmd.startsWith("[consolecmd]")) {
            plugin.getScheduler().onGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), strip(cmd, "[consolecmd]")));
        } else if (cmd.startsWith("[playermsg]")) {
            player.sendMessage(MessageUtils.color(strip(cmd, "[playermsg]")));
        } else if (cmd.startsWith("[broadcast]")) {
            String message = MessageUtils.color(strip(cmd, "[broadcast]"));
            for (Player receiver : broadcastReceivers(Bukkit.getOnlinePlayers(), plugin.getGameManager()::worldEnabled)) {
                receiver.sendMessage(message);
            }
        } else if (cmd.startsWith("[player_as_op]")) {
            plugin.getScheduler().onPlayer(player, () -> CommandUtils.executeAsOp(player, strip(cmd, "[player_as_op]")));
        } else {
            plugin.getLogger().warning("Unknown reward action (expected [consolecmd], [playercmd], ...): " + command);
        }
    }

    /**
     * @return the players whose own world is enabled; 1.2.1 checked the winner's world for everyone
     */
    @Nonnull
    static List<Player> broadcastReceivers(@Nonnull Collection<? extends Player> online, @Nonnull Predicate<Player> worldEnabled) {
        List<Player> receivers = new ArrayList<>();
        for (Player player : online) {
            if (worldEnabled.test(player)) receivers.add(player);
        }
        return receivers;
    }

    private static String strip(String command, String action) {
        return command.substring(action.length()).trim();
    }
}
