package org.nsider.chatgames.model.player;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;
import org.nsider.chatgames.placeholders.LeaderboardSnapshot;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatGamesPlayerManagerTest {

    @TempDir
    Path folder;

    private static final Logger QUIET = Logger.getLogger("ChatGamesPlayerManagerTest");

    private PlayerRepository repository;

    @BeforeEach
    void start() throws SQLException {
        String url = "jdbc:sqlite:" + folder.resolve("manager.db");
        repository = new PlayerRepository(() -> DriverManager.getConnection(url), "chatgames");
        repository.createTables();
        QUIET.setUseParentHandlers(false); // keeps the build output clean
        ChatGamesPlayerManager.initialize(QUIET, repository);
    }

    @AfterEach
    void stop() {
        ChatGamesPlayerManager.shutdown();
    }

    /** Waits until everything queued on the player-data thread so far has run. */
    private static void drain() throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        ChatGamesPlayerManager.runAfterSaves(done::countDown);
        assertTrue(done.await(10, TimeUnit.SECONDS));
    }

    @Test
    void joinLoadsPlayerIntoTheCache() throws Exception {
        UUID uuid = UUID.randomUUID();
        assertNull(ChatGamesPlayerManager.get(uuid));

        ChatGamesPlayerManager.load(uuid);
        drain();

        assertNotNull(ChatGamesPlayerManager.get(uuid));
    }

    @Test
    void theSaveOnQuitLandsBeforeTheLoadOnTheNextJoin() throws Exception {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayerManager.load(uuid);
        drain();
        ChatGamesPlayerManager.get(uuid).addPoints(4);

        ChatGamesPlayerManager.unload(uuid);
        ChatGamesPlayerManager.load(uuid);
        drain();

        assertEquals(4, ChatGamesPlayerManager.get(uuid).getPoints());
    }

    @Test
    void pointsAwardedWhileTheDataIsStillLoadingAreNotLost() throws Exception {
        UUID uuid = UUID.randomUUID();
        CountDownLatch release = new CountDownLatch(1);
        // Hold the data thread so the join's load is still queued when the points arrive
        ChatGamesPlayerManager.runAfterSaves(() -> {
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ChatGamesPlayerManager.load(uuid);
        ChatGamesPlayerManager.modify(uuid, p -> p.addPoints(1));
        release.countDown();
        drain();

        ChatGamesPlayerManager.unload(uuid);
        drain();
        assertEquals(1, repository.load(uuid).getPoints());
    }

    @Test
    void modifyingAnOfflinePlayerSavesThem() throws Exception {
        UUID uuid = UUID.randomUUID();

        ChatGamesPlayerManager.modify(uuid, p -> p.addPoints(3));
        drain();

        assertEquals(3, repository.load(uuid).getPoints());
        assertNull(ChatGamesPlayerManager.get(uuid), "an offline player isn't cached");
    }

    @Test
    void shutdownSavesEveryCachedPlayer() throws Exception {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayerManager.load(uuid);
        drain();
        ChatGamesPlayerManager.get(uuid).addPoints(9);

        ChatGamesPlayerManager.shutdown();

        assertEquals(9, repository.load(uuid).getPoints());
    }

    @Test
    void loadOfflineReadsTheDatabaseOnTheDataThread() throws Exception {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayer saved = repository.load(uuid);
        saved.addPoints(7);
        repository.save(saved.snapshot());
        AtomicReference<ChatGamesPlayer> result = new AtomicReference<>();
        AtomicReference<String> thread = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        ChatGamesPlayerManager.loadOffline(uuid, data -> {
            result.set(data);
            thread.set(Thread.currentThread().getName());
            done.countDown();
        });

        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(7, result.get().getPoints());
        assertEquals("ChatGames-PlayerData", thread.get(), "never the caller's thread");
        assertFalse(ChatGamesPlayerManager.isLoaded(uuid), "reading an offline player doesn't cache them");
    }

    @Test
    void loadOfflineUsesTheCachedDataOfAnOnlinePlayer() throws Exception {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayerManager.load(uuid);
        drain();
        ChatGamesPlayerManager.get(uuid).addPoints(2);
        assertTrue(ChatGamesPlayerManager.isLoaded(uuid));
        AtomicReference<ChatGamesPlayer> result = new AtomicReference<>();

        ChatGamesPlayerManager.loadOffline(uuid, result::set);

        assertEquals(2, result.get().getPoints(), "the unsaved points of the cached copy");
    }

    @Test
    void readLeaderboardSeesPointsSavedJustBefore() throws Exception {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayerManager.load(uuid);
        drain();
        ChatGamesPlayerManager.get(uuid).addPoints(5);
        AtomicReference<LeaderboardSnapshot> result = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);

        ChatGamesPlayerManager.readLeaderboard(id -> "name", snapshot -> {
            result.set(snapshot);
            done.countDown();
        });

        assertTrue(done.await(10, TimeUnit.SECONDS));
        assertEquals(5.0, result.get().points(1).getValue());
        assertEquals("name", result.get().points(1).getName());
    }

    @Test
    void aMoveThatRunsOutOfTimeIsStoppedAndUndoneBeforeShutdownEnds() throws Exception {
        File staged = folder.resolve("migrated-points.yml").toFile();
        byte[] text = (UUID.randomUUID() + ":\n  points: 5\n" + UUID.randomUUID() + ":\n  points: 7\n").getBytes(StandardCharsets.UTF_8);
        Files.write(staged.toPath(), text);
        CountDownLatch release = new CountDownLatch(1);
        ChatGamesPlayerManager.runAfterSaves(() -> {
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        assertFalse(ChatGamesPlayerManager.applyMigratedPoints(staged, 100, TimeUnit.MILLISECONDS));
        release.countDown();
        // What onDisable does next: once it returns, nothing may touch the database any more
        ChatGamesPlayerManager.shutdown();

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + folder.resolve("manager.db"));
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM chatgames")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1), "nothing was written");
        }
        assertArrayEquals(text, Files.readAllBytes(staged.toPath()), "kept for the next start");
    }

    @Test
    void pendingPointsGoToThePlayerWhoJoinsWithThatName() throws Exception {
        UUID ghost = UUID.randomUUID();
        File file = folder.resolve("pending-points.yml").toFile();
        Files.write(file.toPath(), "Ghost: 3\n".getBytes(StandardCharsets.UTF_8));
        PendingPoints pending = PendingPoints.load(file, QUIET);

        ChatGamesPlayerManager.load(ghost);
        ChatGamesPlayerManager.givePendingPoints(() -> pending, "ghost", ghost);
        drain();
        drain(); // the points are handed out in a task of their own

        assertEquals(3, ChatGamesPlayerManager.get(ghost).getPoints());
        assertEquals(3, repository.load(ghost).getPoints(), "saved straight away");
        assertFalse(file.exists(), "given once");
    }

    @Test
    void pendingPointsSurviveAQuitRightAfterTheJoin() throws Exception {
        UUID ghost = UUID.randomUUID();
        File file = folder.resolve("pending-points.yml").toFile();
        Files.write(file.toPath(), "Ghost: 3\n".getBytes(StandardCharsets.UTF_8));
        PendingPoints pending = PendingPoints.load(file, QUIET);
        ChatGamesPlayerManager.load(ghost);
        drain();
        ChatGamesPlayerManager.get(ghost).addPoints(2);

        // They leave after their load but before the pending points are handed out
        CountDownLatch release = new CountDownLatch(1);
        ChatGamesPlayerManager.runAfterSaves(() -> {
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        ChatGamesPlayerManager.givePendingPoints(() -> {
            ChatGamesPlayerManager.unload(ghost);
            return pending;
        }, "Ghost", ghost);
        release.countDown();
        drain();
        drain(); // the points are handed out in a task of their own

        assertEquals(5, repository.load(ghost).getPoints(), "the quit's save doesn't overwrite them");
    }
}

