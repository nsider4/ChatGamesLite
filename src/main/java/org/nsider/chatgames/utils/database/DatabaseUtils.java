package org.nsider.chatgames.utils.database;

import org.nsider.chatgames.database.SqliteConnection;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.annotations.Nullable;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hands out the plugin's database connection. Only the player-data thread should use it.
 */
public final class DatabaseUtils {

    private DatabaseUtils() {}

    @Nullable
    private static SqliteConnection database;

    /**
     * @param connection the open database; must not be null
     */
    public static void initialize(@Nonnull SqliteConnection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("SqliteConnection cannot be null.");
        }
        database = connection;
    }

    /**
     * @return the shared connection; closing it is harmless
     * @throws IllegalStateException if {@link #initialize} has not run
     */
    @Nonnull
    public static Connection getConnection() throws SQLException {
        if (database == null) {
            throw new IllegalStateException("DatabaseUtils has not been initialized. Call initialize() first.");
        }
        return database.get();
    }
}
