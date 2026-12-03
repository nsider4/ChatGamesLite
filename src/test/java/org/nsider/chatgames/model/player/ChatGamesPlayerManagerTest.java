package org.nsider.chatgames.model.player;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatGamesPlayerManagerTest {

    @TempDir
    Path folder;

    private PlayerRepository repository;

    @BeforeEach
    void start() throws SQLException {
        String url = "jdbc:sqlite:" + folder.resolve("manager.db");
        repository = new PlayerRepository(() -> DriverManager.getConnection(url), "chatgames");
        repository.createTables();
        ChatGamesPlayerManager.initialize(Logger.getLogger("test"), repository);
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
}
