package org.nsider.chatgames.tasks;

import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTaskTest {

    @Test
    void neverRepeatsLastGame() {
        List<GameType> games = Arrays.asList(GameType.MATH, GameType.TRIVIA);
        Random random = new Random(7);
        GameType previous = null;
        Set<GameType> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            GameType next = MainTask.pickGame(games, previous, random);
            assertNotEquals(previous, next, "pick " + i + " repeated " + previous);
            seen.add(next);
            previous = next;
        }
        assertEquals(2, seen.size(), "both games take turns");
    }

    @Test
    void singleEnabledGameStillRuns() {
        List<GameType> games = Collections.singletonList(GameType.MATH);
        assertEquals(GameType.MATH, MainTask.pickGame(games, GameType.MATH, new Random()));
    }

    @Test
    void everyEnabledGameGetsPicked() {
        List<GameType> games = Arrays.asList(GameType.MATH, GameType.TRIVIA, GameType.REACTION);
        Set<GameType> seen = new HashSet<>();
        Random random = new Random(11);
        GameType previous = null;
        for (int i = 0; i < 300; i++) {
            previous = MainTask.pickGame(games, previous, random);
            seen.add(previous);
        }
        assertTrue(seen.containsAll(games));
    }

    @Test
    void nothingIsPickedWhenNoGameIsEnabled() {
        assertNull(MainTask.pickGame(Collections.<GameType>emptyList(), null, new Random()));
    }
}
