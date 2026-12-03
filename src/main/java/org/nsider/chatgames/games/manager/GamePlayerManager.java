package org.nsider.chatgames.games.manager;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.config.settings.ConfigPaths;
import org.nsider.chatgames.config.settings.ConfigValue;

/**
 * Counts the players online, for the rotation's minimum player setting.
 */
public class GamePlayerManager {

    public int getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().size();
    }

    /**
     * @return true if at least {@code minimum} players could play: vanished players don't count,
     *         nor (when use-permission-toplay is on) those without {@code chatgames.play}
     */
    public boolean checkMinimumPlayersOnline(int minimum) {
        boolean needPermission = ConfigValue.getBoolean(ConfigPaths.REQUIRE_PERMISSION_TO_PLAY);
        int able = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isVanished(player)) continue;
            if (needPermission && !player.hasPermission(PermissionKey.PLAY.getPermission())) continue;
            able++;
        }
        return able >= minimum;
    }

    private static boolean isVanished(Player player) {
        for (MetadataValue meta : player.getMetadata("vanished")) {
            if (meta.asBoolean()) return true;
        }
        return false;
    }
}
