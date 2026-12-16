package com.vibeflow.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite JDBC connections and schema initialization for VibeFlow.
 * By default, stores the database at {@code ~/.vibeflow/vibeflow.db}.
 */
public class DatabaseManager {

    private static final String DEFAULT_DIR_NAME = ".vibeflow";
    private static final String DEFAULT_DB_FILE = "vibeflow.db";

    private final Path databasePath;
    private final String jdbcUrl;

    public DatabaseManager() {
        this(resolveDefaultDatabasePath());
    }

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + this.databasePath;
        initializeSchema();
    }

    public static Path resolveDefaultDatabasePath() {
        return Path.of(System.getProperty("user.home"), DEFAULT_DIR_NAME, DEFAULT_DB_FILE);
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public String getJdbcUrl() {
        return jdbcUrl;
    }

    /**
     * Opens a new SQLite JDBC connection with foreign key enforcement enabled.
     */
    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return connection;
    }

    private void initializeSchema() {
        Path parent = databasePath.getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException ex) {
                throw new DatabaseException("Failed to create database directory: " + parent, ex);
            }
        }

        String createSongsTable = """
                CREATE TABLE IF NOT EXISTS songs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    artist TEXT NOT NULL,
                    bpm REAL NOT NULL,
                    musical_key TEXT NOT NULL,
                    energy_level INTEGER NOT NULL,
                    duration_seconds INTEGER NOT NULL,
                    genre TEXT NOT NULL DEFAULT ''
                );
                """;

        String createSetlistsTable = """
                CREATE TABLE IF NOT EXISTS setlists (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL UNIQUE,
                    target_duration_minutes INTEGER NOT NULL
                );
                """;

        String createSetlistTracksTable = """
                CREATE TABLE IF NOT EXISTS setlist_tracks (
                    setlist_id INTEGER NOT NULL,
                    position INTEGER NOT NULL,
                    song_id INTEGER NOT NULL,
                    PRIMARY KEY (setlist_id, position),
                    UNIQUE (setlist_id, song_id),
                    FOREIGN KEY (setlist_id) REFERENCES setlists(id) ON DELETE CASCADE,
                    FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
                );
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createSongsTable);
            stmt.execute(createSetlistsTable);
            stmt.execute(createSetlistTracksTable);
        } catch (SQLException ex) {
            throw new DatabaseException(
                    "Failed to initialize SQLite database schema at " + databasePath + ": " + ex.getMessage(),
                    ex
            );
        }
    }
}
