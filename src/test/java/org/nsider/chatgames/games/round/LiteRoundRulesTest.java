package org.nsider.chatgames.games.round;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.games.round.AnswerChecker.Result;
import org.nsider.chatgames.games.round.generators.WordRoundGenerator;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What makes Lite's rounds different from Premium's: one hint, one winner, and the smarter-round rules. */
class LiteRoundRulesTest {

    private static final int ROUNDS = 2000;

    private static RoundContext context(YamlConfiguration settings, long seed) {
        return new RoundContext(settings, new YamlConfiguration(), new YamlConfiguration(), new Random(seed));
    }

    @Test
    void atMostOneHintEvenWhenMaxIsThree() {
        YamlConfiguration section = new YamlConfiguration();
        section.set("hints.enable", true);
        section.set("hints.max", 3);
        section.set("hints.after-percent", 50);
        section.set("timeToGuess_seconds", 20);
        GameSettings settings = new GameSettings(GameType.UNSCRAMBLE, section);
        long[] delays = settings.hintDelaysTicks(3);
        assertEquals(1, delays.length);
        assertEquals(200L, delays[0]);
    }

    @Test
    void winnersAndPointsAreAlwaysOne() {
        YamlConfiguration section = new YamlConfiguration();
        section.set("winners", 5);
        section.set("points", 7);
        section.set("weight", 9);
        GameSettings settings = new GameSettings(GameType.MATH, section);
        assertEquals(1, settings.getWinners());
        assertEquals(1, settings.getPoints());
        assertEquals(1, settings.getWeight());
    }

    @Test
    void mathUsesEveryOperator() {
        YamlConfiguration settings = new YamlConfiguration();
        settings.set("operators", Arrays.asList("+", "-", "x", "/"));
        settings.set("operations", 3);
        Set<String> seen = new HashSet<>();
        RoundGenerator generator = RoundGenerators.get(GameType.MATH);
        assertNotNull(generator);
        for (int seed = 0; seed < ROUNDS; seed++) {
            for (String token : generator.generate(context(settings, seed)).getDisplay().split(" ")) {
                if (token.equals("+") || token.equals("-") || token.equals("x") || token.equals("/")) seen.add(token);
            }
        }
        assertEquals(new HashSet<>(Arrays.asList("+", "-", "x", "/")), seen);
    }

    @Test
    void variableUsesEverySymbol() {
        YamlConfiguration settings = new YamlConfiguration();
        settings.set("data", Arrays.asList("A;3", "B;5", "C;7", "D;11"));
        Set<String> seen = new HashSet<>();
        RoundGenerator generator = RoundGenerators.get(GameType.VARIABLE);
        assertNotNull(generator);
        for (int seed = 0; seed < ROUNDS; seed++) {
            Round round = generator.generate(context(settings, seed));
            for (String symbol : new String[]{"A", "B", "C", "D"}) {
                if (round.getPlaceholders().get("%line_1%").contains(symbol)
                        || round.getPlaceholders().get("%line_2%").contains(symbol)) {
                    seen.add(symbol);
                }
            }
        }
        assertEquals(new HashSet<>(Arrays.asList("A", "B", "C", "D")), seen);
    }

    @Test
    void filloutHidesThePercentageOnce() {
        YamlConfiguration settings = new YamlConfiguration();
        settings.set("difficulty", 30);
        WordRoundGenerator generator = new WordRoundGenerator(GameType.FILLOUT);
        for (int seed = 0; seed < 200; seed++) {
            Round round = generator.generate(context(settings, seed), "Diamond");
            String puzzle = round.getDisplay();
            // round(7 * 0.3) = 2; two distinct positions means exactly two blanks
            assertEquals(2, count(puzzle, '_'), puzzle);
            for (int i = 0; i < puzzle.length(); i++) {
                assertTrue(puzzle.charAt(i) == '_' || puzzle.charAt(i) == "Diamond".charAt(i), puzzle);
            }
        }
        settings.set("difficulty", 1);
        assertEquals(1, count(generator.generate(context(settings, 1), "Diamond").getDisplay(), '_'), "at least one");
    }

    @Test
    void wrongCaseIsReported() {
        Round round = Round.builder(GameType.UNSCRAMBLE, "Diamond").build();
        assertEquals(Result.WRONG_CASE, AnswerChecker.check(round, "diamond", true));
        assertEquals(Result.CORRECT, AnswerChecker.check(round, "Diamond", true));
        assertEquals(Result.CORRECT, AnswerChecker.check(round, "diamond", false));
    }

    @Test
    void accentsAreIgnored() {
        Round round = Round.builder(GameType.UNSCRAMBLE, "Pokémon").build();
        assertEquals(Result.CORRECT, AnswerChecker.check(round, "Pokemon", true));
    }

    @Test
    void clickableAndHoverableGenerateComponents() {
        YamlConfiguration settings = new YamlConfiguration();
        YamlConfiguration words = new YamlConfiguration();
        words.set("hoverable.Words", Arrays.asList("Creeper"));
        RoundContext context = new RoundContext(settings, words, new YamlConfiguration(), new Random(1));

        Round clickable = RoundGenerators.get(GameType.CLICKABLE).generate(context);
        assertNotNull(clickable.getComponent());
        assertEquals("/chatgames " + clickable.getMainAnswer(), clickable.getComponent().getClickCommand());

        Round hoverable = RoundGenerators.get(GameType.HOVERABLE).generate(context);
        assertNotNull(hoverable.getComponent());
        assertEquals("Creeper", hoverable.getMainAnswer());
    }

    private static int count(String text, char c) {
        int n = 0;
        for (char x : text.toCharArray()) if (x == c) n++;
        return n;
    }
}
