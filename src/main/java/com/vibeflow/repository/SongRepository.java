package com.vibeflow.repository;

import com.vibeflow.model.Song;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Song entities.
 * Currently backed by an in-memory repository in Stage 2 and designed to be
 * swapped with an SQLite/JDBC implementation in Stage 5 without altering services or UI.
 */
public interface SongRepository {

    Song save(Song song);

    void update(Song song);

    boolean deleteById(int id);

    Optional<Song> findById(int id);

    List<Song> findAll();

    List<Song> searchByTitleOrArtist(String query);
}
