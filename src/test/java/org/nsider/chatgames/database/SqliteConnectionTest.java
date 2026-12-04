package org.nsider.chatgames.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteConnectionTest {

    @TempDir
    Path folder;

    private static int selectOne(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery("SELECT 1")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void closingWhatGetReturnsKeepsTheConnectionOpen() throws SQLException {
        try (SqliteConnection database = new SqliteConnection(new File(folder.toFile(), "a.db"))) {
            Connection real = database.raw();
            database.get().close();
            assertFalse(real.isClosed());
            assertSame(real, database.raw(), "no reopen needed after a close");
            assertEquals(1, selectOne(database.get()), "the repository closes every connection it takes");
        }
    }

    @Test
    void createsTheFolderAndTheFile() throws SQLException {
        File file = new File(folder.toFile(), "nested/dir/a.db");
        try (SqliteConnection database = new SqliteConnection(file)) {
            selectOne(database.get());
        }
        assertTrue(file.isFile());
    }

    @Test
    void reopensWhenTheConnectionHasDied() throws SQLException {
        try (SqliteConnection database = new SqliteConnection(new File(folder.toFile(), "a.db"))) {
            Connection before = database.raw();
            before.close();

            assertEquals(1, selectOne(database.get()));
            assertNotSame(before, database.raw());
        }
    }

    @Test
    void neverReopensOnceClosed() throws SQLException {
        // After onDisable closes it, a task still running must not open the file again
        SqliteConnection database = new SqliteConnection(new File(folder.toFile(), "a.db"));
        database.close();

        assertThrows(SQLException.class, database::get);
        assertNull(database.raw());
    }
}
