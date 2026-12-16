package com.vibeflow.repository;

import com.vibeflow.model.Setlist;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Setlists and their ordered tracks, with in-memory and SQLite/JDBC implementations.
 */
public interface SetlistRepository {

    Setlist save(Setlist setlist);

    void update(Setlist setlist);

    boolean deleteById(int id);

    Optional<Setlist> findById(int id);

    List<Setlist> findAll();
}
