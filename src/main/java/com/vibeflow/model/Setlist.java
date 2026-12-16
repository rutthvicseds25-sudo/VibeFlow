package com.vibeflow.model;

import com.vibeflow.util.TimeFormatUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Domain model representing a named performance setlist containing an ordered list of songs.
 */
public class Setlist {

    private int id;
    private String name;
    private int targetDurationMinutes;
    private final List<Song> tracks = new ArrayList<>();

    public Setlist(int id, String name, int targetDurationMinutes) {
        this.id = id;
        setName(name);
        setTargetDurationMinutes(targetDurationMinutes);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Setlist name cannot be empty.");
        }
        this.name = name.trim();
    }

    public int getTargetDurationMinutes() {
        return targetDurationMinutes;
    }

    public void setTargetDurationMinutes(int targetDurationMinutes) {
        if (targetDurationMinutes <= 0) {
            throw new IllegalArgumentException("Target duration must be greater than 0 minutes.");
        }
        this.targetDurationMinutes = targetDurationMinutes;
    }

    public int getTargetDurationSeconds() {
        return targetDurationMinutes * 60;
    }

    public List<Song> getTracks() {
        return Collections.unmodifiableList(tracks);
    }

    public void setTracks(List<Song> newTracks) {
        Set<Integer> songIds = new HashSet<>();
        if (newTracks != null) {
            for (Song song : newTracks) {
                if (song == null) {
                    throw new IllegalArgumentException("Setlist tracks cannot contain null songs.");
                }
                if (!songIds.add(song.getId())) {
                    throw new IllegalArgumentException("A song cannot appear more than once in a setlist.");
                }
            }
        }
        tracks.clear();
        if (newTracks != null) {
            tracks.addAll(newTracks);
        }
    }

    public boolean containsSongId(int songId) {
        for (Song track : tracks) {
            if (track.getId() == songId) {
                return true;
            }
        }
        return false;
    }

    public void addTrack(Song song) {
        if (song == null) {
            throw new IllegalArgumentException("Song cannot be null.");
        }
        if (containsSongId(song.getId())) {
            throw new IllegalArgumentException("Track '" + song.getTitle() + "' is already in this setlist.");
        }
        tracks.add(song);
    }

    public void removeTrackAt(int index) {
        if (index < 0 || index >= tracks.size()) {
            throw new IndexOutOfBoundsException("Invalid track position: " + index);
        }
        tracks.remove(index);
    }

    public boolean removeSongById(int songId) {
        return tracks.removeIf(song -> song.getId() == songId);
    }

    public void replaceSong(Song updatedSong) {
        if (updatedSong == null) {
            return;
        }
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).getId() == updatedSong.getId()) {
                tracks.set(i, updatedSong);
            }
        }
    }

    public void moveTrack(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= tracks.size() || toIndex < 0 || toIndex >= tracks.size()) {
            throw new IndexOutOfBoundsException("Track move indices out of range.");
        }
        if (fromIndex == toIndex) {
            return;
        }
        Song song = tracks.remove(fromIndex);
        tracks.add(toIndex, song);
    }

    public int getTrackCount() {
        return tracks.size();
    }

    public int getTotalDurationSeconds() {
        int total = 0;
        for (Song song : tracks) {
            total += song.getDurationSeconds();
        }
        return total;
    }

    public String getFormattedTotalDuration() {
        return TimeFormatUtil.formatMinutesSeconds(getTotalDurationSeconds());
    }

    public String getFormattedTargetDuration() {
        return TimeFormatUtil.formatMinutesSeconds(getTargetDurationSeconds());
    }

    public boolean isOverrun() {
        return getTotalDurationSeconds() > getTargetDurationSeconds();
    }

    @Override
    public String toString() {
        return name + " (" + tracks.size() + " tracks · " + getFormattedTotalDuration() + ")";
    }
}
