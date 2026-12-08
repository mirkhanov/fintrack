package fintrack.dao;

import fintrack.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton that owns the single SQLite connection of the application.
 * The tables are created the first time the connection is opened.
 */
public final class DatabaseManager {

    /** Default database file, created in the working directory. */
    public static final String DEFAULT_URL = "jdbc:sqlite:fintrack.db";

    private static final String CREATE_TRANSACTIONS = """
            CREATE TABLE IF NOT EXISTS transactions (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                type        TEXT NOT NULL,
                amount      TEXT NOT NULL,
                category    TEXT NOT NULL,
                date        TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT ''
            )""";
    private static final String CREATE_BUDGETS = """
            CREATE TABLE IF NOT EXISTS budgets (
                category     TEXT NOT NULL,
                month        TEXT NOT NULL,
                limit_amount TEXT NOT NULL,
                PRIMARY KEY (category, month)
            )""";

    private static DatabaseManager instance;

    private final String url;
    private Connection connection;

    private DatabaseManager(String url) {
        this.url = url;
    }

    /** @return the shared instance; uses {@link #DEFAULT_URL} unless {@link #init(String)} was called first */
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager(DEFAULT_URL);
        }
        return instance;
    }

    /**
     * Points the singleton at another database (tests use {@code jdbc:sqlite::memory:}).
     * Closes the previous connection if there was one.
     */
    public static synchronized void init(String url) {
        if (instance != null) {
            instance.close();
        }
        instance = new DatabaseManager(url);
    }

    /**
     * @return the shared connection, opened (and tables created) on first use
     * @throws DataAccessException if the database cannot be opened
     */
    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(url);
                try (Statement st = connection.createStatement()) {
                    st.execute(CREATE_TRANSACTIONS);
                    st.execute(CREATE_BUDGETS);
                }
            }
            return connection;
        } catch (SQLException e) {
            throw new DataAccessException("Could not open database " + url, e);
        }
    }

    /** Closes the connection. Safe to call more than once. */
    public synchronized void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Could not close database", e);
        } finally {
            connection = null;
        }
    }
}
