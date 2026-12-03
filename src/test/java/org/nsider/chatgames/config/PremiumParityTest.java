package org.nsider.chatgames.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lite's files must be a strict subset of Premium's, so Premium can import a Lite folder key by key.
 * The Premium copies in src/test/resources/premium are Premium 2.0.6's own defaults.
 */
class PremiumParityTest {

    private static final String[] FILES = {"config.yml", "games.yml", "messages.yml", "words.yml", "rewards.yml"};

    private static YamlConfiguration load(String resource) throws IOException {
        try (InputStream in = PremiumParityTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, resource + " is missing from the classpath");
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    /** Every non-section path; a list counts as one leaf, so lists are only compared as present. */
    private static List<String> leaves(ConfigurationSection section) {
        List<String> paths = new ArrayList<>();
        for (String path : section.getKeys(true)) {
            if (!section.isConfigurationSection(path)) paths.add(path);
        }
        return paths;
    }

    @Test
    void everyLiteKeyExistsInPremium() throws IOException {
        for (String file : FILES) {
            YamlConfiguration lite = load(file);
            YamlConfiguration premium = load("premium/" + file);
            List<String> leaves = leaves(lite);
            assertTrue(!leaves.isEmpty(), file + " has no keys");
            for (String path : leaves) {
                assertTrue(premium.contains(path), file + ": '" + path + "' is not in Premium's " + file);
            }
        }
    }

    @Test
    void liteDropsPremiumOnlyCounts() throws IOException {
        YamlConfiguration games = load("games.yml");
        List<String> forbidden = Arrays.asList("winners", "weight", "points", "min-answer-ms", "hints.max");
        assertTrue(games.getKeys(false).size() >= 10, "games.yml should have the 10 games");
        for (String game : games.getKeys(false)) {
            for (String key : forbidden) {
                assertTrue(!games.contains(game + "." + key), game + " has " + key + ", which Lite doesn't write");
            }
        }
    }

    @Test
    void liteHasExactlyItsTenGames() throws IOException {
        List<String> expected = Arrays.asList("unscramble", "unreverse", "reaction", "fillout", "random",
                "math", "variable", "trivia", "clickable", "hoverable");
        YamlConfiguration games = load("games.yml");
        assertTrue(games.getKeys(false).containsAll(expected) && expected.containsAll(games.getKeys(false)),
                "games.yml sections: " + games.getKeys(false));
        YamlConfiguration rewards = load("rewards.yml");
        for (String game : expected) {
            assertTrue(rewards.contains(game + ".rewards.1"), "rewards.yml has no winner spot 1 for " + game);
            assertTrue(load("messages.yml").contains(game + ".correct_message"), "messages.yml has no " + game + " section");
        }
    }
}
