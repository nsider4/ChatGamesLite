package org.nsider.chatgames.commands;

import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.config.PermissionKey;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatGamesCommandTest {

    private static CommandSender sender(String... permissions) {
        Set<String> granted = new HashSet<>(Arrays.asList(permissions));
        return (CommandSender) Proxy.newProxyInstance(ChatGamesCommandTest.class.getClassLoader(), new Class<?>[]{CommandSender.class},
                (proxy, method, args) -> method.getName().equals("hasPermission") ? granted.contains(String.valueOf(args[0])) : null);
    }

    /** Lite's commands only keep their plugin to use later, so tab completion needs none. */
    private static List<String> complete(CommandSender sender, String... args) {
        return new ChatGamesCommand(null).onTabComplete(sender, null, "chatgames", args);
    }

    @Test
    void aPlayerIsOfferedOnlyWhatTheyCanUse() {
        List<String> names = complete(sender("chatgames.help", "chatgames.top", "chatgames.points", "chatgames.toggle"), "");
        assertEquals(Arrays.asList("help", "top", "points", "toggle"), names);
    }

    @Test
    void anAdminIsOfferedEverythingOnlyLiteHas() {
        List<String> names = complete(sender("chatgames.help", "chatgames.top", "chatgames.points", "chatgames.toggle",
                "chatgames.stop", "chatgames.reload", "chatgames.start.*"), "");
        assertEquals(Arrays.asList("help", "top", "points", "toggle", "stop", "reload",
                "unscramble", "math", "trivia", "reaction", "clickable", "random", "unreverse", "variable", "fillout", "hoverable"), names);
    }

    @Test
    void oneStartPermissionOffersOnlyThatGame() {
        List<String> names = complete(sender(PermissionKey.startPermission("math")), "");
        assertEquals(Arrays.asList("math"), names);
        assertFalse(complete(sender(PermissionKey.startPermission("math")), "m").isEmpty());
    }

    @Test
    void namesAreFilteredByWhatIsTyped() {
        List<String> names = complete(sender("chatgames.start.*", "chatgames.stop"), "st");
        assertEquals(Arrays.asList("stop"), names);
    }

    @Test
    void pointsSuggestsPlayersOnlyWithTheOthersPermission() {
        assertTrue(complete(sender("chatgames.points"), "points", "").isEmpty());
    }
}
