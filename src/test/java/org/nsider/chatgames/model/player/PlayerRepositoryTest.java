package org.nsider.chatgames.model.player;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.nsider.chatgames.placeholders.LeaderboardSnapshot;
import org.nsider.chatgames.utils.database.QueryUtils;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerRepositoryTest {

    @TempDir
    Path folder;

    private String url;
    private PlayerRepository repository;

    @BeforeEach
    void createDatabase() throws SQLException {
        url = "jdbc:sqlite:" + folder.resolve("test.db");
        repository = new PlayerRepository(() -> DriverManager.getConnection(url), "chatgames");
        repository.createTables();
        // Running it twice must be harmless: it runs on every startup
        repository.createTables();
    }

    @Test
    void newPlayersGetDefaultRowsOnFirstLoad() throws SQLException {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayer player = repository.load(uuid);

        assertEquals(0, player.getPoints());
        assertTrue(player.isToggled());
        assertTrue(player.isSoundEnabled());
        assertEquals(1, count(uuid), "the main row is written immediately");
    }

    @Test
    void leaderboardsReadEveryPlayersPoints() throws SQLException {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID noPoints = UUID.randomUUID();
        ChatGamesPlayer a = repository.load(first);
        a.addPoints(5);
        repository.save(a.snapshot());
        ChatGamesPlayer b = repository.load(second);
        b.addPoints(9);
        repository.save(b.snapshot());
        repository.load(noPoints);

        LeaderboardSnapshot board = repository.readLeaderboards(uuid -> uuid.equals(first) ? "First" : "Second");
        assertEquals("Second", board.points(1).getName());
        assertEquals(9, (int) board.points(1).getValue());
        assertEquals("First", board.points(2).getName());
        assertNull(board.points(3), "players with 0 points aren't ranked");
        assertEquals(14, board.getTotalPoints());
        assertEquals(2, board.pointsRank(first));
        assertEquals(0, board.pointsRank(noPoints));
    }

    @Test
    void playersWithEqualPointsShareARank() throws SQLException {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        for (UUID id : new UUID[]{a, b}) {
            ChatGamesPlayer p = repository.load(id);
            p.addPoints(7);
            repository.save(p.snapshot());
        }
        ChatGamesPlayer low = repository.load(c);
        low.addPoints(1);
        repository.save(low.snapshot());

        LeaderboardSnapshot board = repository.readLeaderboards(id -> "x");
        assertEquals(1, board.pointsRank(a));
        assertEquals(1, board.pointsRank(b));
        assertEquals(3, board.pointsRank(c), "ranks after a tie skip ahead (1, 1, 3)");
    }

    @Test
    void aSaveReplacesTheRowInsteadOfAddingOne() throws SQLException {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayer player = repository.load(uuid);
        player.addPoints(2);
        repository.save(player.snapshot());
        player.addPoints(3);
        repository.save(player.snapshot());

        assertEquals(1, count(uuid));
        assertEquals(5, repository.load(uuid).getPoints());
    }

    @Test
    void pointsNeverGoNegative() {
        ChatGamesPlayer player = new ChatGamesPlayer(UUID.randomUUID());
        player.addPoints(5);
        assertEquals(0, player.addPoints(-20));
        player.setPoints(-3);
        assertEquals(0, player.getPoints());
    }

    /** Wins arrive on many threads at once; no increment may be lost. */
    @Test
    void concurrentWinsAreAllCounted() throws InterruptedException {
        ChatGamesPlayer player = new ChatGamesPlayer(UUID.randomUUID());
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 1000; i++) {
            pool.execute(() -> player.addPoints(1));
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1000, player.getPoints());
    }

    private int count(UUID uuid) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url)) {
            return QueryUtils.query(connection, "SELECT COUNT(*) FROM chatgames WHERE UUID = ?",
                    rs -> rs.next() ? rs.getInt(1) : 0, uuid.toString());
        }
    }
}
