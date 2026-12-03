package org.nsider.chatgames.model.player;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lite's file must stay readable by Premium, so the table has to match Premium's exactly. */
class LiteSchemaTest {

    @TempDir
    Path folder;

    private String url;
    private PlayerRepository repository;

    @BeforeEach
    void createDatabase() throws SQLException {
        url = "jdbc:sqlite:" + folder.resolve("lite.db");
        repository = new PlayerRepository(() -> DriverManager.getConnection(url), "chatgames");
        repository.createTables();
    }

    @Test
    void mainTableMatchesPremium() throws SQLException {
        List<String> columns = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA table_info(chatgames)")) {
            while (rs.next()) {
                columns.add(rs.getString("name") + " " + rs.getString("type").toUpperCase()
                        + " notnull=" + rs.getInt("notnull") + " pk=" + rs.getInt("pk"));
            }
        }
        assertEquals(Arrays.asList(
                "UUID VARCHAR(36) notnull=1 pk=1",
                "POINTS INT notnull=1 pk=0",
                "toggled BOOLEAN notnull=1 pk=0",
                "sound BOOLEAN notnull=1 pk=0"), columns);
    }

    @Test
    void liteCreatesNoOtherTables() throws SQLException {
        List<String> tables = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table'")) {
            while (rs.next()) tables.add(rs.getString(1));
        }
        assertEquals(Arrays.asList("chatgames"), tables);
    }

    @Test
    void saveLoadRoundTrip() throws SQLException {
        UUID uuid = UUID.randomUUID();
        ChatGamesPlayer player = repository.load(uuid);
        player.addPoints(12);
        player.setToggled(false);
        player.setSoundEnabled(true);
        repository.save(player.snapshot());

        ChatGamesPlayer loaded = repository.load(uuid);
        assertEquals(12, loaded.getPoints());
        assertFalse(loaded.isToggled());
        assertTrue(loaded.isSoundEnabled());
    }
}
