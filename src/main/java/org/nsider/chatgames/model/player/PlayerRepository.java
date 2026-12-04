package org.nsider.chatgames.model.player;

import org.nsider.chatgames.placeholders.LeaderboardSnapshot;
import org.nsider.chatgames.utils.annotations.Nonnull;
import org.nsider.chatgames.utils.database.QueryUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/**
 * Reads and writes one player's data in the ChatGames table.
 *
 * <p>Every method blocks on the database. They are only called from the
 * player-data thread in {@link ChatGamesPlayerManager}, which runs them one at a
 * time and in order, so a save on quit always lands before the next load on join.</p>
 *
 * <p>The table is the same one ChatGames Premium uses, so a Lite file can be opened by Premium.</p>
 */
public final class PlayerRepository {

    /** Opens a database connection; callers close it when done. */
    @FunctionalInterface
    public interface ConnectionSource {
        Connection get() throws SQLException;
    }

    private final ConnectionSource connections;
    private final String mainTable;

    public PlayerRepository(@Nonnull ConnectionSource connections, @Nonnull String mainTable) {
        this.connections = connections;
        this.mainTable = mainTable;
    }

    /**
     * Creates the table if it is missing.
     */
    public void createTables() throws SQLException {
        try (Connection connection = connections.get(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + mainTable + " ("
                    + "UUID VARCHAR(36) NOT NULL,"
                    + "POINTS INT NOT NULL,"
                    + "toggled BOOLEAN NOT NULL,"
                    + "sound BOOLEAN NOT NULL,"
                    + "PRIMARY KEY (UUID))");
        }
    }

    /**
     * Loads a player, creating their row first if they have never played.
     */
    @Nonnull
    public ChatGamesPlayer load(@Nonnull UUID uuid) throws SQLException {
        String id = uuid.toString();
        ChatGamesPlayer player = new ChatGamesPlayer(uuid);

        try (Connection connection = connections.get()) {
            boolean exists = QueryUtils.query(connection,
                    "SELECT POINTS, toggled, sound FROM " + mainTable + " WHERE UUID = ?", rs -> {
                        if (!rs.next()) return false;
                        player.setPoints(rs.getInt("POINTS"));
                        player.setToggled(rs.getBoolean("toggled"));
                        player.setSoundEnabled(rs.getBoolean("sound"));
                        return true;
                    }, id);

            if (!exists) {
                // New player: write the defaults now so leaderboards see them
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO " + mainTable + " (UUID, POINTS, toggled, sound) VALUES (?, ?, ?, ?)")) {
                    QueryUtils.executeUpdate(insert, id, 0, true, true);
                }
            }
        }
        return player;
    }

    /**
     * Writes a snapshot in one statement, so a crash never leaves half a save.
     */
    void save(@Nonnull ChatGamesPlayer.Snapshot data) throws SQLException {
        try (Connection connection = connections.get();
             PreparedStatement main = connection.prepareStatement(
                     "REPLACE INTO " + mainTable + " (UUID, POINTS, toggled, sound) VALUES (?, ?, ?, ?)")) {
            QueryUtils.executeUpdate(main, data.uuid.toString(), data.points, data.toggled, data.soundEnabled);
        }
    }

    /**
     * Sets the points and toggle of many players in one transaction, for the 1.2.1 upgrade: either
     * every player is written or, on any failure, none is. A player with no row yet gets one, with
     * sound on; everything else in their row is kept.
     *
     * @param stop checked before each player; once true, the transaction is rolled back
     * @throws SQLException if a row can't be written or it was stopped; nothing was changed
     */
    void setMigrated(@Nonnull Map<UUID, MigratedPoints.Staged> players, @Nonnull BooleanSupplier stop) throws SQLException {
        try (Connection connection = connections.get()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(
                         "UPDATE " + mainTable + " SET POINTS = ?, toggled = ? WHERE UUID = ?");
                 PreparedStatement insert = connection.prepareStatement(
                         "INSERT INTO " + mainTable + " (UUID, POINTS, toggled, sound) VALUES (?, ?, ?, ?)")) {
                for (Map.Entry<UUID, MigratedPoints.Staged> player : players.entrySet()) {
                    if (stop.getAsBoolean()) throw new SQLException("Stopped before every player was written");
                    String id = player.getKey().toString();
                    MigratedPoints.Staged staged = player.getValue();
                    if (QueryUtils.executeUpdate(update, staged.points, staged.toggled, id) == 0) {
                        QueryUtils.executeUpdate(insert, id, staged.points, staged.toggled, true);
                    }
                }
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollback) {
                    // Keep the error that caused the rollback; it is the one worth reporting
                    e.addSuppressed(rollback);
                }
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        }
    }

    /**
     * Reads every player's points for the leaderboard placeholders. Rows with a malformed UUID are skipped.
     */
    @Nonnull
    public LeaderboardSnapshot readLeaderboards(@Nonnull Function<UUID, String> names) throws SQLException {
        try (Connection connection = connections.get()) {
            List<LeaderboardSnapshot.Row> points = QueryUtils.query(connection,
                    "SELECT UUID, POINTS FROM " + mainTable + " WHERE POINTS > 0", rs -> {
                        List<LeaderboardSnapshot.Row> rows = new ArrayList<>();
                        while (rs.next()) {
                            UUID uuid = parseUuid(rs.getString("UUID"));
                            if (uuid != null) rows.add(new LeaderboardSnapshot.Row(uuid, rs.getInt("POINTS")));
                        }
                        return rows;
                    });
            return LeaderboardSnapshot.build(points, names);
        }
    }

    private static UUID parseUuid(String text) {
        try {
            return text == null ? null : UUID.fromString(text);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
