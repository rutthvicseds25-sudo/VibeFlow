package com.vibeflow.service;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.enums.TransitionLabel;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.model.Song;
import com.vibeflow.model.TransitionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransitionAnalyzerTest {

    private TransitionAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new TransitionAnalyzer();
    }

    @Test
    void analyzesSetlistWithTwoSongs() {
        Setlist setlist = new Setlist(1, "Warmup Duo", 10);
        setlist.addTrack(new Song(1, "Dawn", "Artist A", 100, MusicalKey.C_MAJOR, 4, 210, "Ambient"));
        setlist.addTrack(new Song(2, "Pulse", "Artist B", 104, MusicalKey.A_MINOR, 5, 220, "Indie"));

        SetlistAnalysis analysis = analyzer.analyzeSetlist(setlist);

        assertTrue(analysis.hasTransitions());
        assertEquals(1, analysis.getTransitions().size());
        assertNotNull(analysis.getOverallSmoothnessScore());
        TransitionResult tr = analysis.getTransitions().get(0);
        assertEquals(4.0, tr.getBpmDifference());
        assertEquals(1, tr.getEnergyDifference());
        assertEquals("Relative Major/Minor", tr.getKeyCompatibility());
        assertEquals(TransitionLabel.SMOOTH, tr.getLabel());
        assertTrue(tr.getFinalScore() >= 80 && tr.getFinalScore() <= 100);
        assertFalse(tr.isEstimated());
    }

    @Test
    void analyzesSetlistWithMultipleSongsAndComputesOverallAverage() {
        Setlist setlist = new Setlist(2, "Evening Arc", 20);
        setlist.addTrack(new Song(1, "Track 1", "A", 100, MusicalKey.C_MAJOR, 4, 180, ""));
        setlist.addTrack(new Song(2, "Track 2", "B", 103, MusicalKey.G_MAJOR, 5, 180, ""));
        setlist.addTrack(new Song(3, "Track 3", "C", 138, MusicalKey.F_SHARP_MINOR, 9, 180, ""));

        SetlistAnalysis analysis = analyzer.analyzeSetlist(setlist);

        assertEquals(2, analysis.getTransitions().size());
        int t1 = analysis.getTransitions().get(0).getFinalScore();
        int t2 = analysis.getTransitions().get(1).getFinalScore();
        int expectedAvg = (int) Math.round((t1 + t2) / 2.0);
        assertEquals(expectedAvg, analysis.getOverallSmoothnessScore());
        assertEquals(TransitionLabel.SMOOTH, analysis.getTransitions().get(0).getLabel());
        assertEquals(TransitionLabel.ROUGH_JUMP, analysis.getTransitions().get(1).getLabel());
    }

    @Test
    void identicalBpmEnergyAndKeyScores100Smooth() {
        Song a = new Song(1, "Alpha", "One", 120, MusicalKey.E_MINOR, 6, 200, "");
        Song b = new Song(2, "Beta", "Two", 120, MusicalKey.E_MINOR, 6, 210, "");

        TransitionResult result = analyzer.analyzeTransition(1, a, b);

        assertEquals(0.0, result.getBpmDifference());
        assertEquals(0, result.getEnergyDifference());
        assertEquals("Identical Key", result.getKeyCompatibility());
        assertEquals(100, result.getFinalScore());
        assertEquals(TransitionLabel.SMOOTH, result.getLabel());
    }

    @Test
    void largeBpmDifferenceReducesScoreAndIsExplained() {
        Song slow = new Song(1, "Slow", "One", 80, MusicalKey.C_MAJOR, 5, 200, "");
        Song fast = new Song(2, "Fast", "Two", 140, MusicalKey.C_MAJOR, 5, 200, "");

        TransitionResult result = analyzer.analyzeTransition(1, slow, fast);

        assertEquals(60.0, result.getBpmDifference());
        assertEquals(0.0, result.getBpmScore());
        // 0.40*0 + 0.35*100 + 0.25*100 = 60 -> MODERATE
        assertEquals(60, result.getFinalScore());
        assertEquals(TransitionLabel.MODERATE, result.getLabel());
        assertTrue(result.getExplanation().contains("Large tempo gap"));
    }

    @Test
    void largeEnergyDifferenceReducesScoreAndIsExplained() {
        Song chill = new Song(1, "Chill", "One", 120, MusicalKey.C_MAJOR, 1, 200, "");
        Song peak = new Song(2, "Peak", "Two", 120, MusicalKey.C_MAJOR, 10, 200, "");

        TransitionResult result = analyzer.analyzeTransition(1, chill, peak);

        assertEquals(9, result.getEnergyDifference());
        assertEquals(0.0, result.getEnergyScore());
        // 0.40*100 + 0.35*0 + 0.25*100 = 65 -> MODERATE
        assertEquals(65, result.getFinalScore());
        assertTrue(result.getExplanation().contains("Abrupt energy spike"));
    }

    @Test
    void appliesConfiguredWeightsToAllThreeTransitionFactors() {
        Song from = new Song(1, "From", "Artist", 120, MusicalKey.C_MAJOR, 4, 200, "");
        Song to = new Song(2, "To", "Artist", 130, MusicalKey.G_MAJOR, 6, 200, "");

        TransitionResult result = analyzer.analyzeTransition(1, from, to);

        assertEquals(70.0, result.getBpmScore());
        assertEquals(70.0, result.getEnergyScore());
        assertEquals(82.0, result.getKeyScore());
        assertEquals(73, result.getFinalScore());
        assertTrue(result.getExplanation().contains("Key relation: Adjacent Fifth"));
    }

    @Test
    void distinguishesCompatibleAndIncompatibleMusicalKeys() {
        Song base = new Song(1, "Base", "Artist", 120, MusicalKey.C_MAJOR, 5, 200, "");
        Song relativeMinor = new Song(2, "Relative", "Artist", 120, MusicalKey.A_MINOR, 5, 200, "");
        Song adjacentFifth = new Song(3, "Fifth", "Artist", 120, MusicalKey.G_MAJOR, 5, 200, "");
        Song clashing = new Song(4, "Clash", "Artist", 120, MusicalKey.F_SHARP_MAJOR, 5, 200, "");

        TransitionResult relResult = analyzer.analyzeTransition(1, base, relativeMinor);
        TransitionResult fifthResult = analyzer.analyzeTransition(2, base, adjacentFifth);
        TransitionResult clashResult = analyzer.analyzeTransition(3, base, clashing);

        assertEquals("Relative Major/Minor", relResult.getKeyCompatibility());
        assertEquals("Adjacent Fifth", fifthResult.getKeyCompatibility());
        assertEquals("Distant / Clashing", clashResult.getKeyCompatibility());
        assertTrue(relResult.getKeyScore() > fifthResult.getKeyScore());
        assertTrue(fifthResult.getKeyScore() > clashResult.getKeyScore());
        assertTrue(relResult.getFinalScore() > clashResult.getFinalScore());
    }

    @Test
    void handlesSingleSongSetlistGracefully() {
        Setlist single = new Setlist(3, "Solo", 15);
        single.addTrack(new Song(1, "Lonely Track", "Artist", 110, MusicalKey.D_MINOR, 5, 200, ""));

        SetlistAnalysis analysis = analyzer.analyzeSetlist(single);

        assertFalse(analysis.hasTransitions());
        assertTrue(analysis.getTransitions().isEmpty());
        assertNull(analysis.getOverallSmoothnessScore());
        assertTrue(analysis.getSummaryMessage().contains("Only 1 song"));
    }

    @Test
    void handlesEmptySetlistGracefully() {
        Setlist empty = new Setlist(4, "Empty", 30);

        SetlistAnalysis analysis = analyzer.analyzeSetlist(empty);

        assertFalse(analysis.hasTransitions());
        assertTrue(analysis.getTransitions().isEmpty());
        assertNull(analysis.getOverallSmoothnessScore());
        assertTrue(analysis.getSummaryMessage().contains("no songs"));
    }

    @Test
    void handlesMissingMetadataWithoutCrashingAndMarksEstimated() {
        Song incompleteA = Song.withIncompleteMetadata(10, "Draft A", "Unknown", 0, null, 0, 180, "");
        Song completeB = new Song(11, "Track B", "Artist B", 120, MusicalKey.C_MAJOR, 5, 190, "");

        TransitionResult result = analyzer.analyzeTransition(1, incompleteA, completeB);

        assertTrue(result.isEstimated());
        assertNull(result.getBpmDifference());
        assertNull(result.getEnergyDifference());
        assertEquals("Unknown (Estimated)", result.getKeyCompatibility());
        assertEquals(50, result.getFinalScore());
        assertEquals(TransitionLabel.MODERATE, result.getLabel());
        assertTrue(result.getExplanation().contains("Estimated due to missing"));

        TransitionResult nullSongResult = analyzer.analyzeTransition(2, null, completeB);
        assertTrue(nullSongResult.isEstimated());
        assertEquals(50, nullSongResult.getFinalScore());

        Setlist incompleteSetlist = new Setlist(5, "Incomplete", 10);
        incompleteSetlist.addTrack(incompleteA);
        incompleteSetlist.addTrack(completeB);
        SetlistAnalysis analysis = analyzer.analyzeSetlist(incompleteSetlist);
        assertTrue(analysis.hasTransitions());
        assertEquals(1, analysis.getEstimatedCount());
        assertNotNull(analysis.getOverallSmoothnessScore());
    }
}
