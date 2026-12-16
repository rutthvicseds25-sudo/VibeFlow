package com.vibeflow.repository;

import com.vibeflow.database.DatabaseException;
import com.vibeflow.database.DatabaseManager;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * SQLite/JDBC implementation of {@link SetlistRepository} persisting both setlists
 * and ordered track memberships in {@code setlist_tracks}.
 */
public class SqliteSetlistRepository implements SetlistRepository {

    private final DatabaseManager databaseManager;

    public SqliteSetlistRepository(DatabaseManager databaseManager) {
        this.databaseManager = Objects.requireNonNull(databaseManager, "DatabaseManager is required.");
    }

    @Override
    public Setlist save(Setlist setlist) {
        if (setlist == null) {
            throw new IllegalArgumentException("Setlist cannot be null.");
        }
        String insertSetlistSql = "INSERT INTO setlists (name, target_duration_minutes) VALUES (?, ?);";

        try (Connection conn = databaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(insertSetlistSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, setlist.getName());
                ps.setInt(2, setlist.getTargetDurationMinutes());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        setlist.setId(keys.getInt(1));
                    }
                }
                replaceTracksForSetlist(conn, setlist);
                conn.commit();
                return setlist;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to save setlist \"" + setlist.getName() + "\".", ex);
        }
    }

    @Override
    public void update(Setlist setlist) {
        if (setlist == null) {
            throw new IllegalArgumentException("Setlist cannot be null.");
        }
        String updateSql = "UPDATE setlists SET name = ?, target_duration_minutes = ? WHERE id = ?;";

        try (Connection conn = databaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, setlist.getName());
                ps.setInt(2, setlist.getTargetDurationMinutes());
                ps.setInt(3, setlist.getId());
                int affected = ps.executeUpdate();
                if (affected == 0) {
                    throw new DatabaseException("Setlist with ID " + setlist.getId() + " does not exist.");
                }
                replaceTracksForSetlist(conn, setlist);
                conn.commit();
            } catch (SQLException | DatabaseException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to update setlist \"" + setlist.getName() + "\".", ex);
        }
    }

    @Override
    public boolean deleteById(int id) {
        String sql = "DELETE FROM setlists WHERE id = ?;";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to delete setlist with ID " + id + ".", ex);
        }
    }

    @Override
    public Optional<Setlist> findById(int id) {
        String sql = "SELECT id, name, target_duration_minutes FROM setlists WHERE id = ?;";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Setlist setlist = new Setlist(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("target_duration_minutes")
                );
                setlist.setTracks(loadTracksForSetlist(conn, setlist.getId()));
                return Optional.of(setlist);
            }
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to load setlist with ID " + id + ".", ex);
        }
    }

    @Override
    public List<Setlist> findAll() {
        String sql = "SELECT id, name, target_duration_minutes FROM setlists ORDER BY id ASC;";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Setlist> setlists = new ArrayList<>();
            while (rs.next()) {
                Setlist setlist = new Setlist(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("target_duration_minutes")
                );
                setlist.setTracks(loadTracksForSetlist(conn, setlist.getId()));
                setlists.add(setlist);
            }
            return setlists;
        } catch (SQLException ex) {
            throw new DatabaseException("Failed to load setlists from database.", ex);
        }
    }

    private void replaceTracksForSetlist(Connection conn, Setlist setlist) throws SQLException {
        String deleteTracksSql = "DELETE FROM setlist_tracks WHERE setlist_id = ?;";
        try (PreparedStatement deletePs = conn.prepareStatement(deleteTracksSql)) {
            deletePs.setInt(1, setlist.getId());
            deletePs.executeUpdate();
        }

        List<Song> tracks = setlist.getTracks();
        if (tracks.isEmpty()) {
            return;
        }
        String insertTrackSql = "INSERT INTO setlist_tracks (setlist_id, position, song_id) VALUES (?, ?, ?);";
        try (PreparedStatement insertPs = conn.prepareStatement(insertTrackSql)) {
            for (int pos = 0; pos < tracks.size(); pos++) {
                insertPs.setInt(1, setlist.getId());
                insertPs.setInt(2, pos);
                insertPs.setInt(3, tracks.get(pos).getId());
                insertPs.addBatch();
            }
            insertPs.executeBatch();
        }
    }

    private List<Song> loadTracksForSetlist(Connection conn, int setlistId) throws SQLException {
        String sql = """
                SELECT s.id, s.title, s.artist, s.bpm, s.musical_key, s.energy_level, s.duration_seconds, s.genre
                FROM setlist_tracks st
                INNER JOIN songs s ON st.song_id = s.id
                WHERE st.setlist_id = ?
                ORDER BY st.position ASC;
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, setlistId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Song> tracks = new ArrayList<>();
                while (rs.next()) {
                    tracks.add(SqliteSongRepository.mapRowToSong(rs));
                }
                return tracks;
            }
        }
    }
}
