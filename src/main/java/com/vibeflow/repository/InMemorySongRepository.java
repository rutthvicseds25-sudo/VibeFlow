package com.vibeflow.repository;

import com.vibeflow.model.Song;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Temporary Stage 2 in-memory implementation of {@link SongRepository}.
 * Data stored here lives only for the current application session and will be
 * replaced by SQLite/JDBC persistence in Stage 5.
 */
public class InMemorySongRepository implements SongRepository {

    private final Map<Integer, Song> store = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Song save(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("Song cannot be null.");
        }
        int assignedId = nextId++;
        song.setId(assignedId);
        store.put(assignedId, song);
        return song;
    }

    @Override
    public void update(Song song) {
        if (song == null || !store.containsKey(song.getId())) {
            throw new IllegalArgumentException("Cannot update: song with ID " + (song == null ? "null" : song.getId()) + " does not exist.");
        }
        store.put(song.getId(), song);
    }

    @Override
    public boolean deleteById(int id) {
        return store.remove(id) != null;
    }

    @Override
    public Optional<Song> findById(int id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Song> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Song> searchByTitleOrArtist(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<Song> matches = new ArrayList<>();
        for (Song song : store.values()) {
            boolean matchesTitle = song.getTitle().toLowerCase(Locale.ROOT).contains(normalized);
            boolean matchesArtist = song.getArtist().toLowerCase(Locale.ROOT).contains(normalized);
            if (matchesTitle || matchesArtist) {
                matches.add(song);
            }
        }
        return matches;
    }
}
