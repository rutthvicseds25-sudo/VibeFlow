package com.vibeflow.service;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.enums.SongSortOption;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.repository.InMemorySetlistRepository;
import com.vibeflow.repository.InMemorySongRepository;
import com.vibeflow.util.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CatalogAndSetlistRegressionTest {

    private SongService songService;
    private SetlistService setlistService;

    @BeforeEach
    void setUp() {
        InMemorySongRepository songRepo = new InMemorySongRepository();
        InMemorySetlistRepository setlistRepo = new InMemorySetlistRepository();
        songService = new SongService(songRepo, setlistRepo);
        setlistService = new SetlistService(setlistRepo, songRepo);
    }

    @Test
    void songCrudSearchSortAndValidationWorkAsExpected() {
        Song s1 = songService.addSong("Zebra", "Alpha", "125", MusicalKey.C_MAJOR, "8", "3", "30", "Dance");
        Song s2 = songService.addSong("Aurora", "Beta", "98", MusicalKey.A_MINOR, "4", "4", "00", "Ambient");

        assertEquals(2, songService.getSongCount());
        List<Song> byTitle = songService.searchAndSort("", SongSortOption.TITLE_ASC);
        assertEquals(s2.getId(), byTitle.get(0).getId());
        assertEquals(1, songService.searchAndSort("Alpha", SongSortOption.ID_ASC).size());

        songService.updateSong(s1.getId(), "Zebra Edit", "Alpha", "126", MusicalKey.C_MAJOR, "7", "3", "45", "Pop");
        assertEquals("Zebra Edit", songService.searchAndSort("Zebra Edit", SongSortOption.ID_ASC).get(0).getTitle());

        assertThrows(ValidationException.class,
                () -> songService.addSong("", "Artist", "120", MusicalKey.C_MAJOR, "5", "3", "0", ""));
        assertThrows(ValidationException.class,
                () -> songService.addSong("Title", "Artist", "-5", MusicalKey.C_MAJOR, "5", "3", "0", ""));
        assertThrows(ValidationException.class,
                () -> songService.addSong("Title", "Artist", "120", MusicalKey.C_MAJOR, "11", "3", "0", ""));

        assertTrue(songService.deleteSong(s2.getId()));
        assertEquals(1, songService.getSongCount());
    }

    @Test
    void setlistCrudReorderingAndDuplicatePreventionWork() {
        Song s1 = songService.addSong("First", "Artist", "110", MusicalKey.C_MAJOR, "5", "3", "0", "");
        Song s2 = songService.addSong("Second", "Artist", "114", MusicalKey.G_MAJOR, "6", "4", "0", "");

        Setlist setlist = setlistService.createSetlist("Main Stage", "10");
        setlistService.addSongToSetlist(setlist.getId(), s1.getId());
        setlistService.addSongToSetlist(setlist.getId(), s2.getId());

        assertThrows(ValidationException.class,
                () -> setlistService.addSongToSetlist(setlist.getId(), s1.getId()));

        setlistService.moveTrackDown(setlist.getId(), 0);
        assertEquals(s2.getId(), setlist.getTracks().get(0).getId());
        assertEquals(420, setlist.getTotalDurationSeconds());

        setlistService.removeTrackAt(setlist.getId(), 0);
        assertEquals(1, setlist.getTrackCount());
    }
}
