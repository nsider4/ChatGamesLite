package org.nsider.chatgames.commands;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelpFilterTest {

    /** The commands a player has by default (plugin.yml). */
    private static final Set<String> PLAYER = new HashSet<>(Arrays.asList("help", "top", "points", "toggle"));
    private static final Set<String> KNOWN = new HashSet<>(Arrays.asList("stop", "reload"));

    private static HelpFilter.Access player() {
        return (name, action) -> {
            if (name.equals("(game)")) return false;
            if (!PLAYER.contains(name)) return KNOWN.contains(name) ? false : null;
            return true;
        };
    }

    private static List<String> shippedHelp() throws Exception {
        YamlConfiguration file = new YamlConfiguration();
        try (Reader reader = new InputStreamReader(HelpFilterTest.class.getResourceAsStream("/messages.yml"), StandardCharsets.UTF_8)) {
            file.load(reader);
        }
        return file.getStringList("help_command");
    }

    @Test
    void aPlayerSeesOnlyTheirCommands() throws Exception {
        List<String> help = shippedHelp();
        List<String> shown = HelpFilter.filter(help, player());
        String text = String.join("\n", shown);
        assertTrue(text.contains("/chatgames top"), text);
        assertTrue(text.contains("/chatgames points [player]"), text);
        assertTrue(text.contains("/chatgames toggle"), text);
        assertFalse(text.contains("ADMIN"), "the header goes with its commands");
        assertFalse(text.contains("/chatgames reload"), text);
        assertFalse(text.contains("/chatgames stop"), text);
        assertFalse(text.contains("/chatgames (game)"), text);
        assertTrue(text.contains("GAME TYPES"), "lines naming no command stay");
        assertEquals(help.get(help.size() - 1), shown.get(shown.size() - 1), "the closing line stays");
    }

    @Test
    void anAdminSeesEverything() throws Exception {
        List<String> help = shippedHelp();
        assertEquals(help, HelpFilter.filter(help, (name, action) -> true));
    }

    @Test
    void unknownCommandsAndColourCodesAreHandled() {
        assertEquals(Boolean.TRUE, HelpFilter.usable("&e/chatgames &ltop &8- &7Shows", (n, a) -> n.equals("top")));
        assertEquals(null, HelpFilter.usable("&7Just text", (n, a) -> false));
        // A line an owner added for another plugin's command is kept
        List<String> lines = Arrays.asList("&6", "&e/chatgames mything &8- &7Theirs", "&e/chatgames reload &8- &7Reloads");
        assertEquals(Arrays.asList("&6", "&e/chatgames mything &8- &7Theirs"),
                HelpFilter.filter(lines, (name, action) -> name.equals("reload") ? false : null));
    }
}
