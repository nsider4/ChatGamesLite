package org.nsider.chatgames.commands.sub;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.commands.CommandSupport;
import org.nsider.chatgames.commands.SubCommand;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;
import org.nsider.chatgames.games.manager.RoundAnnouncer;
import org.nsider.chatgames.utils.annotations.Nonnull;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * {@code /chatgames <game> [values]}: starts one game now, e.g. {@code /chatgames unscramble creeper}
 * or {@code /chatgames math 12 x 3}. One instance is registered per game.
 *
 * <p>The values are passed to the game's round generator; each game documents its own
 * in games.yml. A game can be started this way even when it is disabled in the rotation.</p>
 */
public class StartGameCommand extends SubCommand {

    private static final Map<GameType, String> ARGUMENT_HINTS = new HashMap<>();

    static {
        ARGUMENT_HINTS.put(GameType.MATH, "<expression>");
        ARGUMENT_HINTS.put(GameType.RANDOM, "<length>");
        for (GameType word : new GameType[]{GameType.UNSCRAMBLE, GameType.UNREVERSE, GameType.REACTION, GameType.FILLOUT, GameType.HOVERABLE}) {
            ARGUMENT_HINTS.put(word, "<word>");
        }
        ARGUMENT_HINTS.put(GameType.TRIVIA, "<question id>");
    }

    private final ChatGames plugin;
    private final GameType type;

    public StartGameCommand(@Nonnull ChatGames plugin, @Nonnull GameType type) {
        super(type.getConfigKey(), null, false);
        this.plugin = plugin;
        this.type = type;
    }

    @Override
    public boolean canUse(@Nonnull CommandSender sender) {
        return CommandSupport.canStart(sender, type);
    }

    @Override
    public void execute(@Nonnull CommandSender sender, @Nonnull String[] args) {
        if (sender instanceof Player && !plugin.getGameManager().worldEnabled((Player) sender)
                && !ConfigValue.getBoolean(ConfigPaths.ALLOW_STARTING_WHEN_DISABLED)
                && !sender.hasPermission(PermissionKey.START_ALL.getPermission())) {
            CommandSupport.send(sender, MessageKey.CANNOT_START_DISABLED);
            return;
        }
        // Game state lives on the main thread (the global region on Folia), not a player's region
        plugin.getScheduler().onGlobal(() -> {
            if (plugin.getGameManager().isInGame()) {
                CommandSupport.send(sender, MessageKey.GAME_ALREADY_RUNNING);
                return;
            }
            boolean started;
            try {
                started = plugin.getGameManager().startGame(type, args);
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not start " + type.getConfigKey(), e);
                started = false;
            }
            CommandSupport.send(sender, started ? MessageKey.GAME_STARTED : MessageKey.GAME_NOT_STARTED,
                    "%game%", RoundAnnouncer.gameName(type));
        });
    }

    @Nonnull
    @Override
    public List<String> tabComplete(@Nonnull CommandSender sender, @Nonnull String[] args) {
        if (args.length != 1) return Collections.emptyList();
        // A hint of what the game accepts
        String hint = ARGUMENT_HINTS.get(type);
        return hint == null ? Collections.<String>emptyList() : Collections.singletonList(hint);
    }
}
