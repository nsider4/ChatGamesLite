package org.nsider.chatgames.database;

import org.nsider.chatgames.model.player.PlayerRepository;
import org.nsider.chatgames.utils.annotations.Nonnull;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * The one connection to the SQLite file.
 *
 * <p>SQLite allows a single writer and every database call already runs on the single player-data
 * thread, so a pool would only add {@code SQLITE_BUSY} errors. Callers close what {@link #get} returns,
 * as they would a pooled connection; that close does nothing here, and {@link #close()} closes for real.</p>
 *
 * <p>Once {@link #close()} has run it stays closed, so nothing still running after the plugin is
 * disabled can reopen the file.</p>
 *
 * <p>Servers from 1.8 to 1.12 ship a SQLite driver without {@code Connection.isValid}, so the
 * connection is checked with {@code SELECT 1} and reopened if that fails.</p>
 */
public final class SqliteConnection implements PlayerRepository.ConnectionSource, AutoCloseable {

    private final String url;
    private Connection connection;
    private Connection shared;
    private boolean closed;

    public SqliteConnection(@Nonnull File file) throws SQLException {
        File folder = file.getAbsoluteFile().getParentFile();
        if (folder != null && !folder.isDirectory() && !folder.mkdirs()) {
            throw new SQLException("Could not create the folder " + folder);
        }
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("This server has no SQLite driver", e);
        }
        this.url = "jdbc:sqlite:" + file.getAbsolutePath();
        open();
    }

    /**
     * @return the connection, reopened first if the last one stopped working
     * @throws SQLException once {@link #close()} has run: a task still running after the plugin is
     *                      disabled must not open the file again
     */
    @Override
    public synchronized Connection get() throws SQLException {
        if (closed) throw new SQLException("The ChatGames database is closed");
        if (!works()) {
            closeQuietly();
            open();
        }
        return shared;
    }

    /** The real connection, for tests. */
    synchronized Connection raw() {
        return connection;
    }

    @Override
    public synchronized void close() {
        closed = true;
        closeQuietly();
    }

    private boolean works() {
        if (connection == null) return false;
        try (Statement statement = connection.createStatement(); ResultSet rs = statement.executeQuery("SELECT 1")) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    private void open() throws SQLException {
        connection = DriverManager.getConnection(url);
        final Connection real = connection;
        InvocationHandler handler = (proxy, method, args) -> {
            
            if (method.getName().equals("close")) return null;
            try {
                return method.invoke(real, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        shared = (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, handler);
    }

    private void closeQuietly() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // Already unusable; nothing left to release
            }
        }
        connection = null;
        shared = null;
    }
}
