package org.nsider.chatgames.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.config.PermissionKey;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;
import org.nsider.chatgames.other.UpdateChecker;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads a player's data when they join (with any 1.2.1 points waiting for their name, and tells admins about
 * updates); saves and drops it when they leave.
 */
public class LoginListener implements Listener {

    private final ChatGames plugin;
    /** The version each admin was last told about. Lite's database has no room for it, so it lasts until restart. */
    private final Map<UUID, Long> notified = new ConcurrentHashMap<>();

    public LoginListener(ChatGames instance) {
        plugin = instance;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        // Loads (or creates) the player's data off the main thread
        ChatGamesPlayerManager.load(p);
        // Points from 1.2.1 kept under this name until its player joined
        ChatGamesPlayerManager.givePendingPoints(plugin::getPendingPoints, p.getName(), p.getUniqueId());

        // chatgames.reload defaults to op, and lets servers show the notice to staff without op too
        String version = plugin.getLatestVersion();
        if (version != null && p.hasPermission(PermissionKey.RELOAD.getPermission())) {
            notifyUpdateOnce(p, version);
        }
    }

    /** Tells an admin about a new version the first time they join after it came out, not on every join. */
    private void notifyUpdateOnce(Player p, String version) {
        Long key = UpdateChecker.versionKey(version);
        if (key.equals(notified.put(p.getUniqueId(), key))) return;
        MessageUtils.sendMessage(p, "&8[%prefix%&8] &fChatGames Lite &e" + version
                + " &fis available on Spigot &7(you have " + plugin.getDescription().getVersion()
                + ")&f: &e" + plugin.getUpdateChecker().getResourceUrl());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        ChatGamesPlayerManager.unload(e.getPlayer());
    }
}
