package com.vibeflow.repository;

import com.vibeflow.database.DatabaseManager;
import com.vibeflow.enums.MusicalKey;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.service.SetlistService;
import com.vibeflow.service.SongService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqlitePersistenceTest {

    @Test
    void songsPersistAcrossRepositoryReopeningAndSupportCrud(@TempDir Path tempDir) {
        Path databasePath = tempDir.resolve("created").resolve("songs.db");
        DatabaseManager initialManager = new DatabaseManager(databasePath);
        assertTrue(java.nio.file.Files.isDirectory(databasePath.getParent()));
        SqliteSongRepository initialRepository = new SqliteSongRepository(initialManager);

        Song song = initialRepository.save(new Song(
                0, "Night Drive", "Mira", 118, MusicalKey.A_MINOR, 7, 213, "Electronic"
        ));
        int savedId = song.getId();
        assertTrue(savedId > 0);

        SqliteSongRepository reopenedRepository = new SqliteSongRepository(new DatabaseManager(databasePath));
        Song loaded = reopenedRepository.findById(savedId).orElseThrow();
        assertEquals(savedId, loaded.getId());
        assertEquals("Night Drive", loaded.getTitle());
        assertEquals("Mira", loaded.getArtist());
        assertEquals(118, loaded.getBpm());
        assertEquals(MusicalKey.A_MINOR, loaded.getMusicalKey());
        assertEquals(7, loaded.getEnergyLevel());
        assertEquals(213, loaded.getDurationSeconds());
        assertEquals("Electronic", loaded.getGenre());
        assertEquals(1, reopenedRepository.searchByTitleOrArtist("mira").size());

        loaded.setTitle("Night Drive (Edit)");
        reopenedRepository.update(loaded);
        assertEquals("Night Drive (Edit)", reopenedRepository.findById(savedId).orElseThrow().getTitle());
        assertTrue(reopenedRepository.deleteById(savedId));
        assertTrue(reopenedRepository.findAll().isEmpty());
    }

    @Test
    void setlistAndOrderedMembershipPersistAndCanBeEditedAndDeleted(@TempDir Path tempDir) {
        Path databasePath = tempDir.resolve("setlists.db");
        DatabaseManager manager = new DatabaseManager(databasePath);
        SqliteSongRepository songRepository = new SqliteSongRepository(manager);
        SqliteSetlistRepository setlistRepository = new SqliteSetlistRepository(manager);

        Song first = songRepository.save(new Song(0, "First", "Artist", 100, MusicalKey.C_MAJOR, 4, 180, ""));
        Song second = songRepository.save(new Song(0, "Second", "Artist", 104, MusicalKey.G_MAJOR, 5, 190, ""));
        Setlist setlist = setlistRepository.save(new Setlist(0, "Warmup", 20));
        setlist.setTracks(List.of(first, second));
        setlistRepository.update(setlist);
        int savedSetlistId = setlist.getId();

        DatabaseManager reopenedManager = new DatabaseManager(databasePath);
        SqliteSetlistRepository reopenedRepository = new SqliteSetlistRepository(reopenedManager);
        Setlist loaded = reopenedRepository.findById(savedSetlistId).orElseThrow();
        assertEquals(savedSetlistId, loaded.getId());
        assertEquals(List.of(first.getId(), second.getId()),
                loaded.getTracks().stream().map(Song::getId).toList());

        SetlistService reopenedService = new SetlistService(
                reopenedRepository,
                new SqliteSongRepository(reopenedManager)
        );
        Setlist edited = reopenedService.updateSetlist(savedSetlistId, "Evening Set", "25");
        reopenedService.applyTrackOrder(savedSetlistId, List.of(second, first));

        edited = reopenedRepository.findById(savedSetlistId).orElseThrow();
        assertEquals("Evening Set", edited.getName());
        assertEquals(25, edited.getTargetDurationMinutes());
        assertEquals(List.of(second.getId(), first.getId()),
                edited.getTracks().stream().map(Song::getId).toList());
        assertTrue(reopenedRepository.deleteById(savedSetlistId));
        assertTrue(reopenedRepository.findAll().isEmpty());
        assertEquals(2, songRepository.findAll().size(),
                "Deleting a setlist must not delete its library songs.");
    }

    @Test
    void sqliteServicePreventsDuplicateMembershipAndPersistsAcceptedOrder(@TempDir Path tempDir) {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("service.db"));
        SqliteSongRepository songs = new SqliteSongRepository(manager);
        SqliteSetlistRepository setlists = new SqliteSetlistRepository(manager);
        SongService songService = new SongService(songs, setlists);
        SetlistService setlistService = new SetlistService(setlists, songs);

        Song first = songService.addSong("First", "Artist", "100", MusicalKey.C_MAJOR, "4", "3", "0", "");
        Song second = songService.addSong("Second", "Artist", "104", MusicalKey.G_MAJOR, "5", "3", "10", "");
        Setlist setlist = setlistService.createSetlist("Show", "30");
        setlistService.addSongToSetlist(setlist.getId(), first.getId());
        setlistService.addSongToSetlist(setlist.getId(), second.getId());
        assertThrows(IllegalArgumentException.class, () -> setlist.setTracks(List.of(first, first)));

        setlistService.applyTrackOrder(setlist.getId(), List.of(second, first));
        Setlist reopened = new SqliteSetlistRepository(
                new DatabaseManager(tempDir.resolve("service.db"))
        ).findById(setlist.getId()).orElseThrow();
        assertEquals(List.of(second.getId(), first.getId()),
                reopened.getTracks().stream().map(Song::getId).toList());

        assertTrue(songService.deleteSong(second.getId()));
        Setlist afterSongDelete = new SqliteSetlistRepository(
                new DatabaseManager(tempDir.resolve("service.db"))
        ).findById(setlist.getId()).orElseThrow();
        assertEquals(List.of(first.getId()),
                afterSongDelete.getTracks().stream().map(Song::getId).toList());
        assertTrue(setlistService.deleteSetlist(setlist.getId()));
    }
}
