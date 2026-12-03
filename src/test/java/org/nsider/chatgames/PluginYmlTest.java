package org.nsider.chatgames;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;
import org.nsider.chatgames.config.PermissionKey;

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

    /** The permissions block as plain maps: YamlConfiguration would split "chatgames.start.*" into nested sections. */
    @SuppressWarnings("unchecked")
    private static Map<String, Map<String, Object>> permissions() throws Exception {
        try (InputStream in = PluginYmlTest.class.getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(in, "plugin.yml must be on the classpath");
            Map<String, Object> root = (Map<String, Object>) new Yaml().load(new InputStreamReader(in, StandardCharsets.UTF_8));
            Map<String, Map<String, Object>> permissions = (Map<String, Map<String, Object>>) root.get("permissions");
            assertNotNull(permissions, "plugin.yml has a permissions block");
            return permissions;
        }
    }

    /** The permission nodes the code checks, with the start-by-game placeholder expanded to one per game. */
    private static Set<String> checkedNodes() {
        Set<String> nodes = new HashSet<>();
        for (PermissionKey key : PermissionKey.values()) {
            if (key == PermissionKey.START_TYPE) continue;
            nodes.add(key.getPermission());
        }
        for (String game : PermissionKey.GAMES) nodes.add(PermissionKey.startPermission(game));
        return nodes;
    }

    @Test
    void everyPermissionKeyIsDeclared() throws Exception {
        Map<String, Map<String, Object>> permissions = permissions();
        assertEquals(checkedNodes(), permissions.keySet(), "plugin.yml declares exactly the permissions the code checks");
        for (PermissionKey key : PermissionKey.values()) {
            if (key == PermissionKey.START_TYPE) continue;
            Map<String, Object> node = permissions.get(key.getPermission());
            assertEquals(key.getDescription(), node.get("description"), key.getPermission());
            assertEquals(key.getDefaultValue(), String.valueOf(node.get("default")), key.getPermission());
        }
        for (String game : PermissionKey.GAMES) {
            Map<String, Object> node = permissions.get(PermissionKey.startPermission(game));
            assertNotNull(node.get("description"), game);
            assertEquals("op", String.valueOf(node.get("default")), game);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void startStarCoversEveryGame() throws Exception {
        Map<String, Object> children = (Map<String, Object>) permissions().get("chatgames.start.*").get("children");
        Set<String> expected = new HashSet<>();
        for (String game : PermissionKey.GAMES) expected.add(PermissionKey.startPermission(game));
        assertEquals(10, expected.size());
        assertEquals(expected, children.keySet());
        for (Object granted : children.values()) assertEquals(Boolean.TRUE, granted);
    }

    @Test
    void declaresTheCommand() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            YamlConfiguration yml = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            assertEquals("Nsider", yml.getString("author"));
            assertEquals("/<command>", yml.getString("commands.chatgames.usage"));
            assertEquals(java.util.Collections.singletonList("chatgame"), yml.getStringList("commands.chatgames.aliases"));
        }
    }
}
