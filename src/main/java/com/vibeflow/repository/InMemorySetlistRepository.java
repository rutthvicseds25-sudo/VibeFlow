package com.vibeflow.repository;

import com.vibeflow.model.Setlist;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Temporary Stage 2 in-memory implementation of {@link SetlistRepository}.
 * Data stored here lives only for the current application session and will be
 * replaced by SQLite/JDBC persistence in Stage 5.
 */
public class InMemorySetlistRepository implements SetlistRepository {

    private final Map<Integer, Setlist> store = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Setlist save(Setlist setlist) {
        if (setlist == null) {
            throw new IllegalArgumentException("Setlist cannot be null.");
        }
        int assignedId = nextId++;
        setlist.setId(assignedId);
        store.put(assignedId, setlist);
        return setlist;
    }

    @Override
    public void update(Setlist setlist) {
        if (setlist == null || !store.containsKey(setlist.getId())) {
            throw new IllegalArgumentException("Cannot update: setlist does not exist.");
        }
        store.put(setlist.getId(), setlist);
    }

    @Override
    public boolean deleteById(int id) {
        return store.remove(id) != null;
    }

    @Override
    public Optional<Setlist> findById(int id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Setlist> findAll() {
        return new ArrayList<>(store.values());
    }
}
