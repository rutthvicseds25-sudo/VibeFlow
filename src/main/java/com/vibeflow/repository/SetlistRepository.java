package com.vibeflow.repository;

import com.vibeflow.model.Setlist;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Setlist entities and their ordered tracks.
 * Currently backed by an in-memory repository in Stage 2 and designed to be
 * swapped with an SQLite/JDBC implementation in Stage 5 without altering services or UI.
 */
public interface SetlistRepository {

    Setlist save(Setlist setlist);

    void update(Setlist setlist);

    boolean deleteById(int id);

    Optional<Setlist> findById(int id);

    List<Setlist> findAll();
}
