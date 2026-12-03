package org.nsider.chatgames.model.player;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** migrated-points.yml: the 1.2.1 points of known players, written to the database after it opens. */
class MigratedPointsTest {

    private static final UUID STEVE = UUID.fromString("8667ba71-b85a-4004-af54-457a9734eed7");
    private static final String STAGED = STEVE + ":\n  name: Steve\n  points: 5\n  toggled: false\n";

    @TempDir
    File folder;

    private PlayerRepository repository;
    private File file;

    @BeforeEach
    void open() throws SQLException {
        String url = "jdbc:sqlite:" + new File(folder, "chatgames-data.db");
        repository = new PlayerRepository(() -> DriverManager.getConnection(url), "chatgames");
        repository.createTables();
        file = new File(folder, "migrated-points.yml");
    }

    @Test
    void writesPointsAndToggleThenRemovesTheFile() throws Exception {
        Files.write(file.toPath(), STAGED.getBytes(StandardCharsets.UTF_8));

        assertEquals(1, MigratedPoints.apply(file, repository));

        ChatGamesPlayer steve = repository.load(STEVE);
        assertEquals(5, steve.getPoints());
        assertFalse(steve.isToggled());
        assertTrue(steve.isSoundEnabled());
        assertFalse(file.exists());
    }

    @Test
    void applyingTwiceDoesNotDoublePoints() throws Exception {
        // A crash after the writes but before the file was removed: the next start applies it again
        Files.write(file.toPath(), STAGED.getBytes(StandardCharsets.UTF_8));
        MigratedPoints.apply(file, repository);
        Files.write(file.toPath(), STAGED.getBytes(StandardCharsets.UTF_8));
        MigratedPoints.apply(file, repository);

        assertEquals(5, repository.load(STEVE).getPoints());
    }

    @Test
    void noFileNothingToDo() throws Exception {
        assertEquals(0, MigratedPoints.apply(file, repository));
    }

    @Test
    void aBrokenFileIsKept() throws IOException {
        Files.write(file.toPath(), "\tbroken: [".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> MigratedPoints.apply(file, repository));
        assertTrue(file.exists(), "kept for the next start");
    }
}
