package org.nsider.chatgames.commands.sub;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.nsider.chatgames.commands.CommandSupport;
import org.nsider.chatgames.commands.SubCommand;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.model.player.ChatGamesPlayer;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.utils.annotations.Nonnull;

/**
 * {@code /chatgames toggle}: turns chat games on or off for the player who ran it.
 */
public class ToggleCommand extends SubCommand {

    public ToggleCommand() {
        super("toggle", PermissionKey.TOGGLE.getPermission(), true);
    }

    @Override
    public void execute(@Nonnull CommandSender sender, @Nonnull String[] args) {
        // Their own data, in memory; it is saved by the autosave and when they leave
        ChatGamesPlayer data = ChatGamesPlayerManager.get(((Player) sender).getUniqueId());
        if (data == null) {
            // Loaded a moment after joining
            CommandSupport.send(sender, MessageKey.DATA_LOADING);
            return;
        }
        boolean on = !data.isToggled();
        data.setToggled(on);
        CommandSupport.send(sender, MessageKey.TOGGLE_GAME, "%state%", CommandSupport.state(on));
    }
}
