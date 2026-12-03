package org.nsider.chatgames.commands.sub;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.commands.SubCommand;
import org.nsider.chatgames.config.ConfigManager;
import org.nsider.chatgames.config.MessageKey;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.model.player.ChatGamesPlayer;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.placeholders.LeaderboardSnapshot;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * {@code /chatgames top}: the 10 players with the most points.
 */
public class TopCommand extends SubCommand {

    /** How many players the list shows. */
    private static final int SHOWN = 10;

    private final ChatGames plugin;

    public TopCommand(@Nonnull ChatGames plugin) {
        super("top", PermissionKey.TOP.getPermission(), false);
        this.plugin = plugin;
    }

    @Override
    public void execute(@Nonnull CommandSender sender, @Nonnull String[] args) {
        // The board is read on the player-data thread, after the saves of everyone online; names are
        // looked up there too, off the main thread
        ChatGamesPlayerManager.readLeaderboard(uuid -> Bukkit.getOfflinePlayer(uuid).getName(), snapshot -> {
            if (snapshot == null) return;
            int own = 0;
            if (sender instanceof Player) {
                ChatGamesPlayer data = ChatGamesPlayerManager.get(((Player) sender).getUniqueId());
                if (data != null) own = data.getPoints();
            }
            List<String> lines = lines(snapshot, own, key -> ConfigManager.getMessages().get(key));
            plugin.getScheduler().global(() -> {
                for (String line : lines) MessageUtils.sendMessage(sender, line);
            });
        });
    }

    /**
     * The messages of the list, from messages.yml's {@code top} section; blank ones are left out.
     *
     * @param ownPoints the viewer's points, or 0 if they have none or aren't a player
     */
    @Nonnull
    public static List<String> lines(@Nonnull LeaderboardSnapshot snapshot, int ownPoints, @Nonnull Function<MessageKey, String> text) {
        List<String> lines = new ArrayList<>();
        if (snapshot.points(1) == null) {
            add(lines, text.apply(MessageKey.TOP_NO_DATA));
            return lines;
        }
        add(lines, text.apply(MessageKey.TOP_HEADER));
        add(lines, text.apply(MessageKey.TOP_SEPARATORS));
        for (int place = 1; place <= SHOWN; place++) {
            LeaderboardSnapshot.Entry entry = snapshot.points(place);
            if (entry == null) break;
            add(lines, text.apply(MessageKey.TOP_FORMAT)
                    .replace("%spot%", String.valueOf(place))
                    .replace("%player%", entry.getName())
                    .replace("%points%", String.valueOf((int) entry.getValue())));
        }
        add(lines, text.apply(MessageKey.TOP_SEPARATORS));
        if (ownPoints > 0) {
            add(lines, text.apply(MessageKey.TOP_PLAYER_STAT_FORMAT).replace("%player_points%", String.valueOf(ownPoints)));
        }
        add(lines, text.apply(MessageKey.TOP_FOOTER));
        return lines;
    }

    private static void add(List<String> lines, String line) {
        if (!line.isEmpty()) lines.add(line);
    }
}
