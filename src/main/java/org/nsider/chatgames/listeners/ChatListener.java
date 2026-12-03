package org.nsider.chatgames.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.games.round.AnswerChecker;

/**
 * Hands chat to the running chat game as an answer. Async chat thread.
 *
 * <p>Runs at LOWEST so it reads the message as typed: chat plugins rewrite it at later
 * priorities. Cancelled messages still count, since some chat plugins cancel every message
 * and send their own. A message that wins (or gives the answer away) is cancelled.</p>
 */
public class ChatListener implements Listener {

    private final ChatGames plugin;

    public ChatListener(ChatGames instance) {
        this.plugin = instance;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        String message = AnswerChecker.plain(event.getMessage());
        if (plugin.getGameManager().getAnswerHandler().onChat(event.getPlayer(), message)) {
            event.setCancelled(true);
        }
    }
}
