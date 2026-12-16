package com.vibeflow.service;

import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.repository.SetlistRepository;
import com.vibeflow.repository.SongRepository;
import com.vibeflow.util.ValidationException;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Business service for creating setlists, managing target durations,
 * adding/removing tracks, and reordering tracks manually.
 */
public class SetlistService {

    private final SetlistRepository setlistRepository;
    private final SongRepository songRepository;

    public SetlistService(SetlistRepository setlistRepository, SongRepository songRepository) {
        this.setlistRepository = Objects.requireNonNull(setlistRepository, "SetlistRepository is required.");
        this.songRepository = Objects.requireNonNull(songRepository, "SongRepository is required.");
    }

    public Setlist createSetlist(String name, String targetMinutesText) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Please enter a setlist name.");
        }
        int targetMinutes = parsePositiveMinutes(targetMinutesText);

        String trimmedName = name.trim();
        for (Setlist existing : setlistRepository.findAll()) {
            if (existing.getName().equalsIgnoreCase(trimmedName)) {
                throw new ValidationException("A setlist named '" + trimmedName + "' already exists.");
            }
        }

        Setlist setlist = new Setlist(0, trimmedName, targetMinutes);
        return setlistRepository.save(setlist);
    }

    public Setlist updateTargetDuration(int setlistId, String targetMinutesText) {
        Setlist setlist = requireSetlist(setlistId);
        return updateSetlist(setlistId, setlist.getName(), targetMinutesText);
    }

    public Setlist updateSetlist(int setlistId, String name, String targetMinutesText) {
        Setlist setlist = requireSetlist(setlistId);
        if (name == null || name.isBlank()) {
            throw new ValidationException("Please enter a setlist name.");
        }
        int targetMinutes = parsePositiveMinutes(targetMinutesText);
        String trimmedName = name.trim();
        for (Setlist existing : setlistRepository.findAll()) {
            if (existing.getId() != setlistId && existing.getName().equalsIgnoreCase(trimmedName)) {
                throw new ValidationException("A setlist named '" + trimmedName + "' already exists.");
            }
        }
        setlist.setName(trimmedName);
        setlist.setTargetDurationMinutes(targetMinutes);
        setlistRepository.update(setlist);
        return setlist;
    }

    public boolean deleteSetlist(int setlistId) {
        return setlistRepository.deleteById(setlistId);
    }

    public Setlist addSongToSetlist(int setlistId, int songId) {
        Setlist setlist = requireSetlist(setlistId);
        Song song = songRepository.findById(songId)
                .orElseThrow(() -> new ValidationException("Selected song is no longer in the Song Library."));

        if (setlist.containsSongId(song.getId())) {
            throw new ValidationException("'" + song.getTitle() + "' is already in this setlist.");
        }

        setlist.addTrack(song);
        setlistRepository.update(setlist);
        return setlist;
    }

    public Setlist removeTrackAt(int setlistId, int trackIndex) {
        Setlist setlist = requireSetlist(setlistId);
        if (trackIndex < 0 || trackIndex >= setlist.getTrackCount()) {
            throw new ValidationException("Please select a track to remove.");
        }
        setlist.removeTrackAt(trackIndex);
        setlistRepository.update(setlist);
        return setlist;
    }

    public Setlist moveTrackUp(int setlistId, int trackIndex) {
        Setlist setlist = requireSetlist(setlistId);
        if (trackIndex <= 0 || trackIndex >= setlist.getTrackCount()) {
            throw new ValidationException("Selected track is already at the top.");
        }
        setlist.moveTrack(trackIndex, trackIndex - 1);
        setlistRepository.update(setlist);
        return setlist;
    }

    public Setlist moveTrackDown(int setlistId, int trackIndex) {
        Setlist setlist = requireSetlist(setlistId);
        if (trackIndex < 0 || trackIndex >= setlist.getTrackCount() - 1) {
            throw new ValidationException("Selected track is already at the bottom.");
        }
        setlist.moveTrack(trackIndex, trackIndex + 1);
        setlistRepository.update(setlist);
        return setlist;
    }

    /**
     * Applies an optimized track sequence to an existing setlist after verifying
     * that all original songs are preserved without duplicates.
     */
    public Setlist applyTrackOrder(int setlistId, List<Song> orderedTracks) {
        Setlist setlist = requireSetlist(setlistId);
        if (orderedTracks == null || orderedTracks.size() != setlist.getTrackCount()) {
            throw new ValidationException("Optimized sequence does not match the current setlist tracks.");
        }

        Set<Integer> expectedIds = new HashSet<>();
        for (Song track : setlist.getTracks()) {
            expectedIds.add(track.getId());
        }

        Set<Integer> incomingIds = new HashSet<>();
        for (Song track : orderedTracks) {
            if (track == null || !incomingIds.add(track.getId())) {
                throw new ValidationException("Optimized sequence contains duplicate or missing songs.");
            }
        }
        if (!expectedIds.equals(incomingIds)) {
            throw new ValidationException("Optimized sequence must contain the exact same songs as the setlist.");
        }

        setlist.setTracks(orderedTracks);
        setlistRepository.update(setlist);
        return setlist;
    }

    public List<Setlist> getAllSetlists() {
        return setlistRepository.findAll();
    }

    public Setlist findSetlistById(int setlistId) {
        return setlistRepository.findById(setlistId).orElse(null);
    }

    public int getSetlistCount() {
        return setlistRepository.findAll().size();
    }

    private Setlist requireSetlist(int setlistId) {
        return setlistRepository.findById(setlistId)
                .orElseThrow(() -> new ValidationException("Please select or create a setlist first."));
    }

    private int parsePositiveMinutes(String targetMinutesText) {
        int targetMinutes;
        try {
            targetMinutes = Integer.parseInt(targetMinutesText == null ? "" : targetMinutesText.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Target duration must be a whole number of minutes.");
        }
        if (targetMinutes <= 0 || targetMinutes > 600) {
            throw new ValidationException("Target duration must be between 1 and 600 minutes.");
        }
        return targetMinutes;
    }
}
