package com.vibeflow.engine;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.model.OptimizationResult;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.service.TransitionAnalyzer;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SetlistOptimizerTest {

    @Test
    void greedyOptimizationComparesScoresAndPreservesEverySongOnce() {
        Setlist setlist = new Setlist(1, "Late Night", 30);
        Song opener = new Song(1, "Quiet Start", "A", 100, MusicalKey.C_MAJOR, 2, 180, "");
        Song distant = new Song(2, "Peak", "B", 165, MusicalKey.F_SHARP_MAJOR, 10, 200, "");
        Song bridge = new Song(3, "Bridge", "C", 104, MusicalKey.G_MAJOR, 4, 190, "");
        Song closer = new Song(4, "Drift", "D", 108, MusicalKey.A_MINOR, 5, 210, "");
        setlist.setTracks(List.of(distant, closer, opener, bridge));

        OptimizationResult result = new SetlistOptimizer(new TransitionAnalyzer()).optimize(setlist);

        assertEquals(opener.getId(), result.getOpeningSong().getId());
        assertEquals(setlist.getTracks().stream().map(Song::getId).toList(),
                result.getOriginalOrder().stream().map(Song::getId).toList());
        List<Integer> optimizedIds = result.getOptimizedOrder().stream().map(Song::getId).toList();
        assertEquals(setlist.getTrackCount(), optimizedIds.size());
        assertEquals(Set.copyOf(setlist.getTracks().stream().map(Song::getId).toList()), new HashSet<>(optimizedIds));
        assertEquals(optimizedIds.size(), new HashSet<>(optimizedIds).size());
        assertNotNull(result.getOriginalAnalysis().getOverallSmoothnessScore());
        assertNotNull(result.getOptimizedAnalysis().getOverallSmoothnessScore());
        assertEquals(
                result.getOptimizedAnalysis().getOverallSmoothnessScore()
                        - result.getOriginalAnalysis().getOverallSmoothnessScore(),
                result.getScoreDelta()
        );
        assertEquals(List.of(distant, closer, opener, bridge), setlist.getTracks());
    }

    @Test
    void preferredOpeningSongIsUsedAndShortSetlistsReturnExplanation() {
        Setlist setlist = new Setlist(2, "Short Set", 10);
        Song first = new Song(10, "First", "A", 100, MusicalKey.C_MAJOR, 3, 180, "");
        Song preferred = new Song(11, "Preferred", "B", 120, MusicalKey.G_MAJOR, 6, 190, "");
        setlist.setTracks(List.of(first, preferred));

        OptimizationResult optimized = new SetlistOptimizer(new TransitionAnalyzer()).optimize(setlist, preferred);
        assertEquals(preferred.getId(), optimized.getOpeningSong().getId());
        assertEquals(preferred.getId(), optimized.getOptimizedOrder().get(0).getId());

        Setlist single = new Setlist(3, "Solo", 10);
        single.addTrack(first);
        OptimizationResult tooShort = new SetlistOptimizer(new TransitionAnalyzer()).optimize(single);
        assertEquals(single.getTracks(), tooShort.getOptimizedOrder());
        assertTrue(tooShort.getSummaryMessage().contains("at least 2 songs"));
    }
}
