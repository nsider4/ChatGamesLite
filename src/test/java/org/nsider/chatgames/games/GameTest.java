package org.nsider.chatgames.games;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.nsider.chatgames.api.GameType;
import org.nsider.chatgames.api.PlayerResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    @Test
    void onlyOneClaimWins() {
        Game game = new Game(GameType.UNSCRAMBLE, "creeper", 1);
        UUID first = UUID.randomUUID();

        PlayerResult placed = game.claimPlace(first);
        assertNotNull(placed);
        assertEquals(1, placed.getPlace());
        assertTrue(game.isFull());
        assertNull(game.claimPlace(UUID.randomUUID()), "a one-winner game has no second place");
        assertEquals(1, game.getResultsByPlace().size());
    }

    @Test
    void aPlayerCanOnlyPlaceOnce() {
        Game game = new Game(GameType.MATH, "12", 3);
        UUID player = UUID.randomUUID();

        assertNotNull(game.claimPlace(player));
        assertNull(game.claimPlace(player));
        assertEquals(1, game.getResultsByPlace().size());
    }

    @Test
    void finishAfterWinIsIgnored() {
        Game game = new Game(GameType.REACTION, "go", 1);
        assertNotNull(game.claimPlace(UUID.randomUUID()));

        assertTrue(game.finish(), "the first caller ends the game");
        assertFalse(game.finish(), "the timer finishing after the win is ignored");
        assertNull(game.claimPlace(UUID.randomUUID()), "a finished game takes no more winners");
    }

    @Test
    void timeIsMeasuredFromTheStartOfTheGame() throws InterruptedException {
        Game game = new Game(GameType.REACTION, "go", 1);
        Thread.sleep(50);
        PlayerResult result = game.claimPlace(UUID.randomUUID());

        // Windows may wake a sleeping thread a few ms early
        assertTrue(result.getTime() >= 0.04, "time was " + result.getTime());
        assertTrue(result.getTime() < 5, "time was " + result.getTime());
    }

    @Test
    void maxWinnersIsAtLeastOne() {
        assertEquals(1, new Game(GameType.TRIVIA, "a", 0).getMaxWinners());
    }

    /**
     * Fifty players answer at the same instant from different threads, the way async chat
     * delivers them. Exactly one must win, and the game must be concluded exactly once.
     */
    @RepeatedTest(20)
    void simultaneousAnswersGiveExactlyOneWinner() throws Exception {
        int players = 50;
        Game game = new Game(GameType.UNSCRAMBLE, "zombie", 1);

        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger finishers = new AtomicInteger();

        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            tasks.add(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (game.claimPlace(UUID.randomUUID()) != null) {
                    winners.incrementAndGet();
                }
                // The timer and the winner both try to end the game
                if (game.finish()) finishers.incrementAndGet();
            });
        }
        tasks.forEach(pool::submit);
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1, winners.get());
        assertEquals(1, finishers.get(), "the game must be concluded exactly once");
    }
}
