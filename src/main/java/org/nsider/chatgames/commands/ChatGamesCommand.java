package org.nsider.chatgames.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.commands.sub.HelpCommand;
import org.nsider.chatgames.commands.sub.PointsCommand;
import org.nsider.chatgames.commands.sub.ReloadCommand;
import org.nsider.chatgames.commands.sub.StartGameCommand;
import org.nsider.chatgames.commands.sub.StopCommand;
import org.nsider.chatgames.commands.sub.ToggleCommand;
import org.nsider.chatgames.commands.sub.TopCommand;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /chatgames}: routes the first argument to a {@link SubCommand}, ignoring case.
 * Plain {@code /chatgames} shows the help.
 */
public class ChatGamesCommand implements TabExecutor {

    private final ChatGames plugin;
    /** Sub-commands by lower-case name. */
    private final Map<String, SubCommand> commands = new LinkedHashMap<>();
    /** In registration order, for tab completion. */
    private final List<SubCommand> registered = new ArrayList<>();

    public ChatGamesCommand(@Nonnull ChatGames plugin) {
        this.plugin = plugin;
        register(new HelpCommand(this::helpAccess));
        register(new TopCommand(plugin));
        register(new PointsCommand(plugin));
        register(new ToggleCommand());
        register(new StopCommand(plugin));
        register(new ReloadCommand(plugin));
        for (GameType type : GameType.values()) {
            register(new StartGameCommand(plugin, type));
        }
    }

    /**
     * Makes this the executor and tab completer of {@code /chatgames}.
     */
    public void bind(@Nonnull PluginCommand command) {
        command.setExecutor(this);
        command.setTabCompleter(this);
    }

    /** What a sender can use, for the help list. "(game)" there stands for any start command. */
    private HelpFilter.Access helpAccess(CommandSender sender) {
        return (name, action) -> {
            if (name.equals("(game)") || name.equals("<game>")) {
                for (GameType type : GameType.values()) {
                    if (CommandSupport.canStart(sender, type)) return true;
                }
                return false;
            }
            SubCommand sub = commands.get(name);
            return sub == null ? null : sub.canUse(sender);
        };
    }

    private void register(SubCommand command) {
        registered.add(command);
        commands.put(command.getName().toLowerCase(Locale.ROOT), command);
    }

    @Override
    public boolean onCommand(@Nonnull CommandSender sender, @Nonnull Command command, @Nonnull String label, @Nonnull String[] args) {
        if (args.length == 0) {
            args = new String[]{"help"};
        }

        SubCommand sub = commands.get(args[0].toLowerCase(Locale.ROOT));
        if (sub == null) {
            // Clicking the Clickable game's text runs /chatgames <key>
            if (args.length == 1 && sender instanceof Player
                    && plugin.getGameManager().getAnswerHandler().onClick((Player) sender, args[0])) {
                return true;
            }
            send(sender, MessageKey.UNKNOWN_COMMAND);
            return true;
        }
        if (!sub.canUse(sender)) {
            send(sender, MessageKey.NOT_ENOUGH_PERMISSIONS);
            return true;
        }
        if (sub.isPlayerOnly() && !(sender instanceof Player)) {
            send(sender, MessageKey.PLAYER_ONLY_COMMAND);
            return true;
        }

        sub.execute(sender, Arrays.copyOfRange(args, 1, args.length));
        return true;
    }

    @Override
    public List<String> onTabComplete(@Nonnull CommandSender sender, @Nonnull Command command, @Nonnull String alias, @Nonnull String[] args) {
        if (args.length == 1) {
            List<String> names = new ArrayList<>();
            for (SubCommand sub : registered) {
                if (sub.canUse(sender)) names.add(sub.getName());
            }
            return MessageUtils.filterSuggestions(names, args[0]);
        }

        SubCommand sub = commands.get(args[0].toLowerCase(Locale.ROOT));
        if (sub == null || !sub.canUse(sender)) {
            return Collections.emptyList();
        }
        return sub.tabComplete(sender, Arrays.copyOfRange(args, 1, args.length));
    }

    private static void send(CommandSender sender, MessageKey key) {
        MessageUtils.sendMessage(sender, ConfigManager.getMessages().get(key));
    }
}
