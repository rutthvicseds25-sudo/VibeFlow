package com.vibeflow.service;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.enums.SongSortOption;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.repository.SetlistRepository;
import com.vibeflow.repository.SongRepository;
import com.vibeflow.util.ValidationException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Business service handling validation, CRUD, searching, and sorting for the Song Library.
 */
public class SongService {

    private final SongRepository songRepository;
    private final SetlistRepository setlistRepository;

    public SongService(SongRepository songRepository, SetlistRepository setlistRepository) {
        this.songRepository = Objects.requireNonNull(songRepository, "SongRepository is required.");
        this.setlistRepository = Objects.requireNonNull(setlistRepository, "SetlistRepository is required.");
    }

    public Song addSong(
            String title,
            String artist,
            String bpmText,
            MusicalKey musicalKey,
            String energyText,
            String minutesText,
            String secondsText,
            String genre) {
        ValidatedSongInput input = validateInputs(
                title, artist, bpmText, musicalKey, energyText, minutesText, secondsText, genre
        );

        Song song = new Song(
                0,
                input.title,
                input.artist,
                input.bpm,
                input.musicalKey,
                input.energyLevel,
                input.durationSeconds,
                input.genre
        );
        return songRepository.save(song);
    }

    public Song updateSong(
            int songId,
            String title,
            String artist,
            String bpmText,
            MusicalKey musicalKey,
            String energyText,
            String minutesText,
            String secondsText,
            String genre) {
        Song existing = songRepository.findById(songId)
                .orElseThrow(() -> new ValidationException("Selected song was not found."));

        ValidatedSongInput input = validateInputs(
                title, artist, bpmText, musicalKey, energyText, minutesText, secondsText, genre
        );

        existing.setTitle(input.title);
        existing.setArtist(input.artist);
        existing.setBpm(input.bpm);
        existing.setMusicalKey(input.musicalKey);
        existing.setEnergyLevel(input.energyLevel);
        existing.setDurationSeconds(input.durationSeconds);
        existing.setGenre(input.genre);

        songRepository.update(existing);

        // Keep any setlists referencing this song synchronized
        for (Setlist setlist : setlistRepository.findAll()) {
            if (setlist.containsSongId(existing.getId())) {
                setlist.replaceSong(existing);
                setlistRepository.update(setlist);
            }
        }
        return existing;
    }

    public boolean deleteSong(int songId) {
        boolean deleted = songRepository.deleteById(songId);
        if (deleted) {
            for (Setlist setlist : setlistRepository.findAll()) {
                if (setlist.removeSongById(songId)) {
                    setlistRepository.update(setlist);
                }
            }
        }
        return deleted;
    }

    public List<Song> searchAndSort(String query, SongSortOption sortOption) {
        List<Song> results = new ArrayList<>(songRepository.searchByTitleOrArtist(query));
        SongSortOption effectiveSort = (sortOption == null) ? SongSortOption.ID_ASC : sortOption;
        results.sort(comparatorFor(effectiveSort));
        return results;
    }

    public List<Song> getAllSongs() {
        return searchAndSort("", SongSortOption.ID_ASC);
    }

    public int getSongCount() {
        return songRepository.findAll().size();
    }

    /**
     * Populates a small set of starter songs for quick academic demonstration if the library is empty.
     *
     * @return number of demo songs added
     */
    public int loadSampleCatalogIfEmpty() {
        if (!songRepository.findAll().isEmpty()) {
            return 0;
        }
        List<Song> samples = List.of(
                new Song(0, "Dawn Horizon", "Lumen Echo", 96, MusicalKey.A_MINOR, 4, 215, "Ambient"),
                new Song(0, "Velvet Pulse", "Nora Sol", 104, MusicalKey.C_MAJOR, 5, 232, "Indie Pop"),
                new Song(0, "Lavender Sky", "Kairo", 112, MusicalKey.G_MAJOR, 6, 204, "Synthwave"),
                new Song(0, "Midnight Drift", "Aurelia", 120, MusicalKey.E_MINOR, 8, 248, "Deep House"),
                new Song(0, "Solar Flare", "Vespera", 124, MusicalKey.D_MAJOR, 9, 226, "Nu-Disco"),
                new Song(0, "Quiet Afterglow", "Soren Vale", 92, MusicalKey.F_MAJOR, 3, 255, "Downtempo")
        );
        for (Song sample : samples) {
            songRepository.save(sample);
        }
        return samples.size();
    }

    private Comparator<Song> comparatorFor(SongSortOption option) {
        return switch (option) {
            case TITLE_ASC -> Comparator.comparing(s -> s.getTitle().toLowerCase());
            case BPM_ASC -> Comparator.comparingDouble(Song::getBpm).thenComparingInt(Song::getId);
            case BPM_DESC -> Comparator.comparingDouble(Song::getBpm).reversed().thenComparingInt(Song::getId);
            case ENERGY_ASC -> Comparator.comparingInt(Song::getEnergyLevel).thenComparingInt(Song::getId);
            case ENERGY_DESC -> Comparator.comparingInt(Song::getEnergyLevel).reversed().thenComparingInt(Song::getId);
            case ID_ASC -> Comparator.comparingInt(Song::getId);
        };
    }

    private ValidatedSongInput validateInputs(
            String title,
            String artist,
            String bpmText,
            MusicalKey musicalKey,
            String energyText,
            String minutesText,
            String secondsText,
            String genre) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("Please enter a song title.");
        }
        if (artist == null || artist.isBlank()) {
            throw new ValidationException("Please enter an artist name.");
        }
        if (musicalKey == null) {
            throw new ValidationException("Please select a musical key.");
        }

        double bpm;
        try {
            bpm = Double.parseDouble(bpmText == null ? "" : bpmText.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("BPM must be a valid positive number (e.g., 120).");
        }
        if (Double.isNaN(bpm) || Double.isInfinite(bpm) || bpm <= 0 || bpm > 400) {
            throw new ValidationException("BPM must be greater than 0 and at most 400.");
        }

        int energy;
        try {
            energy = Integer.parseInt(energyText == null ? "" : energyText.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Energy level must be a whole number between 1 and 10.");
        }
        if (energy < Song.MIN_ENERGY || energy > Song.MAX_ENERGY) {
            throw new ValidationException("Energy level must be between 1 and 10.");
        }

        int minutes;
        int seconds;
        try {
            minutes = Integer.parseInt(minutesText == null || minutesText.isBlank() ? "0" : minutesText.trim());
            seconds = Integer.parseInt(secondsText == null || secondsText.isBlank() ? "0" : secondsText.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException("Duration minutes and seconds must be whole numbers.");
        }
        if (minutes < 0 || seconds < 0 || seconds >= 60) {
            throw new ValidationException("Duration seconds must be between 0 and 59 (minutes >= 0).");
        }
        int totalSeconds = minutes * 60 + seconds;
        if (totalSeconds <= 0) {
            throw new ValidationException("Duration must be greater than 0:00.");
        }

        return new ValidatedSongInput(
                title.trim(),
                artist.trim(),
                bpm,
                musicalKey,
                energy,
                totalSeconds,
                genre == null ? "" : genre.trim()
        );
    }

    private record ValidatedSongInput(
            String title,
            String artist,
            double bpm,
            MusicalKey musicalKey,
            int energyLevel,
            int durationSeconds,
            String genre) {
    }
}
