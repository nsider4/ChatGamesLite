package org.nsider.chatgames.games.round;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Generates many rounds of every chat game from the default config files, so a
 * broken default (or a YAML typo) fails the build instead of a live server.
 */
class RoundGeneratorsTest {

    private static final int ROUNDS = 300;

    private static YamlConfiguration games;
    private static YamlConfiguration words;
    private static YamlConfiguration messages;

    @BeforeAll
    static void loadDefaults() throws IOException {
        games = load("games.yml");
        words = load("words.yml");
        messages = load("messages.yml");
    }

    private static YamlConfiguration load(String name) throws IOException {
        try (Reader reader = new InputStreamReader(new FileInputStream("src/main/resources/" + name), StandardCharsets.UTF_8)) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(reader);
            assertFalse(config.getKeys(false).isEmpty(), name + " didn't parse");
            return config;
        }
    }

    private static RoundContext context(GameType type, long seed) {
        return new RoundContext(games.getConfigurationSection(type.getConfigKey()), words,
                messages.getConfigurationSection(type.getConfigKey()), new Random(seed));
    }

    private static Round generate(GameType type, long seed, String... args) {
        RoundGenerator generator = RoundGenerators.get(type);
        assertNotNull(generator, type + " has no generator");
        return generator.generate(context(type, seed), args);
    }

    @Test
    void everyChatGameHasDefaultsAndGeneratesPlayableRounds() {
        for (GameType type : GameType.values()) {
            assertNotNull(games.getConfigurationSection(type.getConfigKey()), type + " missing from games.yml");
            ConfigurationSection section = messages.getConfigurationSection(type.getConfigKey());
            assertNotNull(section, type + " missing from messages.yml");
            assertFalse(section.getStringList("correct_message").isEmpty(), type + " has no correct_message");
            assertFalse(section.getStringList("time_expired_message").isEmpty(), type + " has no time_expired_message");
            assertFalse(section.getStringList("gameStartAnnouncement").isEmpty(), type + " has no gameStartAnnouncement");

            for (int seed = 0; seed < ROUNDS; seed++) {
                Round round = generate(type, seed);
                String answer = round.getMainAnswer();
                assertFalse(answer.trim().isEmpty(), type + " gave an empty answer");
                assertEquals(AnswerChecker.Result.CORRECT, AnswerChecker.check(round, answer, true),
                        type + " doesn't accept its own answer " + answer);
                for (String hint : round.getHints()) {
                    assertNotEquals(answer, hint, type + " hint gives the whole answer away");
                }
            }
        }
    }

    @Test
    void solvedMathEvaluatesToItsAnswer() {
        for (int seed = 0; seed < ROUNDS; seed++) {
            Round round = generate(GameType.MATH, seed);
            assertFalse(round.getDisplay().contains("?"), "Lite only has the solve mode: " + round.getDisplay());
            assertEquals(Long.parseLong(round.getMainAnswer()), evaluate(round.getDisplay()), round.getDisplay());
        }
    }

    @Test
    void mathAcceptsAnExpressionFromTheCommand() {
        Round round = generate(GameType.MATH, 1, "12", "x", "3", "+", "1");
        assertEquals("37", round.getMainAnswer());
        assertEquals("12 x 3 + 1", round.getDisplay());
    }

    @Test
    void unscrambleAndFilloutHideTheWordFairly() {
        for (int seed = 0; seed < ROUNDS; seed++) {
            Round scrambled = generate(GameType.UNSCRAMBLE, seed);
            char[] a = scrambled.getMainAnswer().toCharArray();
            char[] b = scrambled.getDisplay().toCharArray();
            Arrays.sort(a);
            Arrays.sort(b);
            assertTrue(Arrays.equals(a, b), "scramble must use the same letters");

            Round fillout = generate(GameType.FILLOUT, seed);
            String word = fillout.getMainAnswer();
            String puzzle = fillout.getDisplay();
            assertEquals(word.length(), puzzle.length());
            assertTrue(puzzle.contains("_"), "at least one letter is hidden: " + puzzle);
            for (int i = 0; i < word.length(); i++) {
                assertTrue(puzzle.charAt(i) == '_' || puzzle.charAt(i) == word.charAt(i));
            }
        }
    }

    @Test
    void variableAnswersAreTheMissingDifference() {
        for (int seed = 0; seed < ROUNDS; seed++) {
            Round round = generate(GameType.VARIABLE, seed);
            assertTrue(Integer.parseInt(round.getMainAnswer()) > 0, "the unknown symbol is worth something");
            assertTrue(round.getPlaceholders().get("%line_3%").contains(round.getPlaceholders().get("%symbol%")));
        }
    }

    @Test
    void hintDelaysSpreadOverTheRound() {
        YamlConfiguration settings = new YamlConfiguration();
        settings.set("timeToGuess_seconds", 20);
        settings.set("hints.enable", true);
        settings.set("hints.after-percent", 50);
        settings.set("hints.max", 1);
        long[] delays = new GameSettings(GameType.UNSCRAMBLE, settings).hintDelaysTicks(3);
        assertTrue(Arrays.equals(new long[]{200}, delays), Arrays.toString(delays));
        assertEquals(0, new GameSettings(GameType.UNSCRAMBLE, settings).hintDelaysTicks(0).length, "never more than prepared");
    }

    /** A plain evaluator, independent of the generator's own. */
    private static long evaluate(String expression) {
        String[] tokens = expression.split(" ");
        List<Long> terms = new ArrayList<>();
        List<String> signs = new ArrayList<>();
        long term = Long.parseLong(tokens[0]);
        for (int i = 1; i < tokens.length; i += 2) {
            long next = Long.parseLong(tokens[i + 1]);
            switch (tokens[i]) {
                case "x": term *= next; break;
                case "/":
                    assertEquals(0, term % next, "inexact division in " + expression);
                    term /= next;
                    break;
                default:
                    terms.add(term);
                    signs.add(tokens[i]);
                    term = next;
            }
        }
        terms.add(term);
        long result = terms.get(0);
        for (int i = 0; i < signs.size(); i++) {
            result += signs.get(i).equals("+") ? terms.get(i + 1) : -terms.get(i + 1);
        }
        return result;
    }
}
