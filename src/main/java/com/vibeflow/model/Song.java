package com.vibeflow.model;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.util.TimeFormatUtil;

import java.util.Objects;

/**
 * Domain model representing a music track in the VibeFlow Song Library.
 */
public class Song {

    public static final int MIN_ENERGY = 1;
    public static final int MAX_ENERGY = 10;

    private int id;
    private String title;
    private String artist;
    private double bpm;
    private MusicalKey musicalKey;
    private int energyLevel;
    private int durationSeconds;
    private String genre;

    public Song(
            int id,
            String title,
            String artist,
            double bpm,
            MusicalKey musicalKey,
            int energyLevel,
            int durationSeconds,
            String genre) {
        this.id = id;
        setTitle(title);
        setArtist(artist);
        setBpm(bpm);
        setMusicalKey(musicalKey);
        setEnergyLevel(energyLevel);
        setDurationSeconds(durationSeconds);
        setGenre(genre);
    }

    /**
     * Private constructor for creating a Song instance with incomplete or invalid metadata
     * (used to test and handle degraded metadata gracefully in flow analysis and reports).
     */
    private Song(
            int id,
            String title,
            String artist,
            double bpm,
            MusicalKey musicalKey,
            int energyLevel,
            int durationSeconds,
            String genre,
            boolean bypassValidation) {
        this.id = id;
        this.title = (title == null) ? "" : title.trim();
        this.artist = (artist == null) ? "" : artist.trim();
        this.bpm = bpm;
        this.musicalKey = musicalKey;
        this.energyLevel = energyLevel;
        this.durationSeconds = durationSeconds;
        this.genre = (genre == null) ? "" : genre.trim();
    }

    /**
     * Creates a Song instance without throwing validation exceptions on missing metadata.
     * Intended for resilient handling and testing of incomplete track metadata.
     */
    public static Song withIncompleteMetadata(
            int id,
            String title,
            String artist,
            double bpm,
            MusicalKey musicalKey,
            int energyLevel,
            int durationSeconds,
            String genre) {
        return new Song(id, title, artist, bpm, musicalKey, energyLevel, durationSeconds, genre, true);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Song title cannot be empty.");
        }
        this.title = title.trim();
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        if (artist == null || artist.isBlank()) {
            throw new IllegalArgumentException("Artist name cannot be empty.");
        }
        this.artist = artist.trim();
    }

    public double getBpm() {
        return bpm;
    }

    public void setBpm(double bpm) {
        if (Double.isNaN(bpm) || Double.isInfinite(bpm) || bpm <= 0) {
            throw new IllegalArgumentException("BPM must be a positive number.");
        }
        this.bpm = bpm;
    }

    public MusicalKey getMusicalKey() {
        return musicalKey;
    }

    public void setMusicalKey(MusicalKey musicalKey) {
        this.musicalKey = Objects.requireNonNull(musicalKey, "Musical key is required.");
    }

    public int getEnergyLevel() {
        return energyLevel;
    }

    public void setEnergyLevel(int energyLevel) {
        if (energyLevel < MIN_ENERGY || energyLevel > MAX_ENERGY) {
            throw new IllegalArgumentException("Energy level must be between 1 and 10.");
        }
        this.energyLevel = energyLevel;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duration must be greater than 0 seconds.");
        }
        this.durationSeconds = durationSeconds;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = (genre == null) ? "" : genre.trim();
    }

    public int getMinutesPart() {
        return durationSeconds / 60;
    }

    public int getSecondsPart() {
        return durationSeconds % 60;
    }

    public String getFormattedDuration() {
        if (durationSeconds <= 0) {
            return "0:00";
        }
        return TimeFormatUtil.formatMinutesSeconds(durationSeconds);
    }

    public String getFormattedBpm() {
        if (Double.isNaN(bpm) || Double.isInfinite(bpm) || bpm <= 0) {
            return "Unknown";
        }
        if (Math.abs(bpm - Math.rint(bpm)) < 0.001) {
            return String.valueOf((int) Math.rint(bpm));
        }
        return String.format("%.1f", bpm);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Song other)) {
            return false;
        }
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        String safeTitle = (title == null || title.isBlank()) ? "Untitled Track" : title;
        String safeArtist = (artist == null || artist.isBlank()) ? "Unknown Artist" : artist;
        String safeKey = (musicalKey == null) ? "Unknown Key" : musicalKey.getDisplayName();
        return safeTitle + " — " + safeArtist + " (" + getFormattedBpm() + " BPM, " + safeKey + ")";
    }
}
