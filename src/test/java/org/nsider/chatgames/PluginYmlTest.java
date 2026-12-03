package org.nsider.chatgames;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class PluginYmlTest {

    @Test
    void declaresLiteIdentity() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(in, "plugin.yml must be on the classpath");
            YamlConfiguration yml = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            assertEquals("ChatGames", yml.getString("name"));
            assertEquals("org.nsider.chatgames.ChatGames", yml.getString("main"));
            assertTrue(yml.getBoolean("folia-supported"));
            assertEquals("2.0.0", yml.getString("version"));
        }
    }
}
