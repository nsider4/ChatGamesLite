package org.nsider.chatgames.config.settings;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.config.MessageKey;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigPathsTest {

    private static YamlConfiguration bundled(String name) throws IOException {
        try (InputStream in = ConfigPathsTest.class.getClassLoader().getResourceAsStream(name)) {
            assertNotNull(in, name + " is missing from the jar");
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyPathHasADefault() throws IOException {
        for (ConfigPaths path : ConfigPaths.values()) {
            String file = path.getSource().name().toLowerCase(Locale.ROOT) + ".yml";
            assertTrue(bundled(file).isSet(path.path()), path.name() + " ('" + path.path() + "') is not set in the bundled " + file);
        }
    }

    @Test
    void everyMessageKeyHasADefault() throws IOException {
        YamlConfiguration messages = bundled("messages.yml");
        for (MessageKey key : MessageKey.values()) {
            assertTrue(messages.isString(key.getPath()), key.name() + " ('" + key.getPath() + "') is not a string in messages.yml");
        }
    }

    @Test
    void everyConfigYmlKeyHasAnEntry() throws IOException {
        // The spec's config.yml row: later tasks read settings through ConfigPaths, so none may be missing
        java.util.Set<String> covered = new java.util.HashSet<>();
        for (ConfigPaths path : ConfigPaths.values()) covered.add(path.path());
        for (String key : bundled("config.yml").getKeys(true)) {
            if (bundled("config.yml").isConfigurationSection(key)) continue;
            assertTrue(covered.contains(key), "config.yml key '" + key + "' has no ConfigPaths entry");
        }
    }
}
