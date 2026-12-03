package org.nsider.chatgames.commands.sub;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.commands.CommandSupport;
import org.nsider.chatgames.commands.SubCommand;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.model.player.ChatGamesPlayer;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.utils.annotations.Nonnull;

import java.util.Collections;
import java.util.List;

/**
 * {@code /chatgames points [player]}: your own points, or another player's with
 * {@code chatgames.points.others}.
 */
public class PointsCommand extends SubCommand {

    private final ChatGames plugin;

    public PointsCommand(@Nonnull ChatGames plugin) {
        super("points", PermissionKey.POINTS.getPermission(), false);
        this.plugin = plugin;
    }

    @Override
    public void execute(@Nonnull CommandSender sender, @Nonnull String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                CommandSupport.usage(sender, "/chatgames points <player>");
                return;
            }
            ChatGamesPlayer data = ChatGamesPlayerManager.get(((Player) sender).getUniqueId());
            if (data == null) {
                // Loaded a moment after joining
                CommandSupport.send(sender, MessageKey.DATA_LOADING);
                return;
            }
            CommandSupport.send(sender, MessageKey.PLAYER_POINTS, "%amount%", String.valueOf(data.getPoints()));
            return;
        }

        if (!sender.hasPermission(PermissionKey.POINTS_OTHERS.getPermission())) {
            CommandSupport.send(sender, MessageKey.NOT_ENOUGH_PERMISSIONS);
            return;
        }
        // An offline player is read on the player-data thread; the reply goes back to the global one
        CommandSupport.findPlayer(plugin, sender, args[0], target ->
                ChatGamesPlayerManager.loadOffline(target.getUniqueId(), data -> {
                    if (data == null) return;
                    String points = String.valueOf(data.getPoints());
                    plugin.getScheduler().global(() -> CommandSupport.send(sender, MessageKey.PLAYER_POINTS_OTHER,
                            "%player%", CommandSupport.nameOf(target, args[0]), "%amount%", points));
                }));
    }

    @Nonnull
    @Override
    public List<String> tabComplete(@Nonnull CommandSender sender, @Nonnull String[] args) {
        return args.length == 1 && sender.hasPermission(PermissionKey.POINTS_OTHERS.getPermission())
                ? CommandSupport.onlinePlayerNames(args[0]) : Collections.<String>emptyList();
    }
}
