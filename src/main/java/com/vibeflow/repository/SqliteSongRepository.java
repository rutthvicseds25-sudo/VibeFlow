package com.vibeflow.repository;

import com.vibeflow.database.DatabaseException;
import com.vibeflow.database.DatabaseManager;
import com.vibeflow.enums.MusicalKey;
import com.vibeflow.model.Song;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * SQLite/JDBC implementation of {@link SongRepository} using prepared statements.
 */
public class SqliteSongRepository implements SongRepository {

    private final DatabaseManager databaseManager;

    public SqliteSongRepository(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "DatabaseManager is required.");
    }

    @Override
    public Song save(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("Song cannot be null.");
        }
        String sql = """
                INSERT INTO songs (title, artist, bpm, musical_key, energy_level, duration_seconds, genre)
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindSongParameters(ps, song);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    song.setId(keys.getInt(1));
                }
            }
            return song;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to save song \"" + song.getTitle() + "\" to database.", ex);
        }
    }

    @Override
    public void update(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("Song cannot be null.");
        }
        String sql = """
                UPDATE songs
                SET title = ?, artist = ?, bpm = ?, musical_key = ?, energy_level = ?, duration_seconds = ?, genre = ?
                WHERE id = ?;
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindSongParameters(ps, song);
            ps.setInt(8, song.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DatabaseException("Song with ID " + song.getId() + " was not found in database.");
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to update song \"" + song.getTitle() + "\".", ex);
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM songs WHERE id = ?;";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to delete song with ID " + id + ".", ex);
        }
    }

    @Override
    public Optional<Song> findById(int id) {
        String sql = """
                SELECT id, title, artist, bpm, musical_key, energy_level, duration_seconds, genre
                FROM songs
                WHERE id = ?;
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToSong(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to load song with ID " + id + ".", ex);
        }
    }

    @Override
    public List<Song> findAll() {
        String sql = """
                SELECT id, title, artist, bpm, musical_key, energy_level, duration_seconds, genre
                FROM songs
                ORDER BY id ASC;
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Song> songs = new ArrayList<>();
            while (rs.next()) {
                songs.add(mapRowToSong(rs));
            }
            return songs;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to load songs from database.", ex);
        }
    }

    @Override
    public List<Song> searchByTitleOrArtist(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
        String sql = """
                SELECT id, title, artist, bpm, musical_key, energy_level, duration_seconds, genre
                FROM songs
                WHERE LOWER(title) LIKE ? OR LOWER(artist) LIKE ?
                ORDER BY id ASC;
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                List<Song> matches = new ArrayList<>();
                while (rs.next()) {
                    matches.add(mapRowToSong(rs));
                }
                return matches;
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to search songs in database.", ex);
        }
    }

    private static void bindSongParameters(PreparedStatement ps, Song song) throws SQLException {
        ps.setString(1, song.getTitle());
        ps.setString(2, song.getArtist());
        ps.setDouble(3, song.getBpm());
        ps.setString(4, song.getMusicalKey().name());
        ps.setInt(5, song.getEnergyLevel());
        ps.setInt(6, song.getDurationSeconds());
        ps.setString(7, song.getGenre() == null ? "" : song.getGenre());
    }

    static Song mapRowToSong(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String title = rs.getString("title");
        String artist = rs.getString("artist");
        double bpm = rs.getDouble("bpm");
        String keyRaw = rs.getString("musical_key");
        int energyLevel = rs.getInt("energy_level");
        int durationSeconds = rs.getInt("duration_seconds");
        String genre = rs.getString("genre");

        MusicalKey key = parseMusicalKey(keyRaw);
        if (title == null || title.isBlank()
                || artist == null || artist.isBlank()
                || bpm <= 0
                || key == null
                || energyLevel < Song.MIN_ENERGY || energyLevel > Song.MAX_ENERGY
                || durationSeconds <= 0) {
            return Song.withIncompleteMetadata(id, title, artist, bpm, key, energyLevel, durationSeconds, genre);
        }
        return new Song(id, title, artist, bpm, key, energyLevel, durationSeconds, genre);
    }

    private static MusicalKey parseMusicalKey(String keyRaw) {
        if (keyRaw == null || keyRaw.isBlank()) {
            return null;
        }
        try {
            return MusicalKey.valueOf(keyRaw.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
