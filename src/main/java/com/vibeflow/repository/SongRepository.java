package com.vibeflow.repository;

import com.vibeflow.model.Song;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Song entities, with in-memory and SQLite/JDBC implementations.
 */
public interface SongRepository {

    Song save(Song song);

    void update(Song song);

    boolean deleteById(int id);

    Optional<Song> findById(int id);

    List<Song> findAll();

    List<Song> searchByTitleOrArtist(String query);
}
