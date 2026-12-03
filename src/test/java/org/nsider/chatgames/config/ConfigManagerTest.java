package org.nsider.chatgames.config;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nsider.chatgames.ChatGames;
import org.nsider.chatgames.utils.messages.MessageUtils;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerTest {

    /** A plugin that never touches a server: the data folder is a temp dir, resources come from the classpath. */
    private static final class TestPlugin extends ChatGames {
        TestPlugin(File dataFolder) {
            super(new JavaPluginLoader(Bukkit.getServer()),
                    new PluginDescriptionFile("ChatGames", "2.0.0", "org.nsider.chatgames.ChatGames"),
                    dataFolder, new File(dataFolder, "ChatGames.jar"));
        }
    }

    @BeforeAll
    static void fakeServer() {
        if (Bukkit.getServer() != null) return;
        // The broken-file test makes the plugin log a SEVERE on purpose; keep the build output clean
        Logger quiet = Logger.getLogger("ConfigManagerTest");
        quiet.setLevel(Level.OFF);
        // PluginLogger sets its own level to ALL, so cutting the handlers is what silences it
        quiet.setUseParentHandlers(false);
        Server server = (Server) Proxy.newProxyInstance(ConfigManagerTest.class.getClassLoader(), new Class<?>[]{Server.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getLogger": return quiet;
                        case "getName": return "Test";
                        case "getVersion": return "test";
                        case "getBukkitVersion": return "1.21.1-R0.1-SNAPSHOT";
                        case "hashCode": return 1;
                        case "equals": return proxy == args[0];
                        case "toString": return "FakeServer";
                        default: return null;
                    }
                });
        Bukkit.setServer(server);
    }

    @Test
    void brokenFileKeepsPreviousValues(@TempDir File folder) throws Exception {
        ChatGames plugin = new TestPlugin(folder);
        MessageUtils.initialize(plugin);
        ConfigManager.initialize(plugin);
        assertEquals(20, ConfigManager.getGames().getInt("unscramble.timeToGuess_seconds"));

        File games = new File(folder, "games.yml");
        assertTrue(games.exists(), "initialize should write the default games.yml");
        Files.write(games.toPath(), "unscramble:\n\ttimeToGuess_seconds: 99\n".getBytes(StandardCharsets.UTF_8));

        List<ConfigLoadError> errors = ConfigManager.reload();

        assertEquals(1, errors.size());
        assertEquals("games.yml", errors.get(0).getFile());
        assertTrue(errors.get(0).getLine() > 0, "the error should name the line");
        assertEquals(20, ConfigManager.getGames().getInt("unscramble.timeToGuess_seconds"));

        // Fixing the file lets the next reload pick the new value up
        Files.write(games.toPath(), "unscramble:\n  timeToGuess_seconds: 99\n".getBytes(StandardCharsets.UTF_8));
        assertTrue(ConfigManager.reload().isEmpty());
        assertEquals(99, ConfigManager.getGames().getInt("unscramble.timeToGuess_seconds"));
    }
}
