package org.nsider.chatgames.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.nsider.chatgames.model.player.ChatGamesPlayerManager;

/**
 * Loads a player's data when they join; saves and drops it when they leave.
 */
public class LoginListener implements Listener {

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        // Loads (or creates) the player's data off the main thread
        ChatGamesPlayerManager.load(e.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        ChatGamesPlayerManager.unload(e.getPlayer());
    }
}
