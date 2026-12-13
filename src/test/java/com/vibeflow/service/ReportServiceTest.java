package com.vibeflow.service;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.Song;
import com.vibeflow.util.TimeFormatUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(new TransitionAnalyzer());
    }

    @Test
    void generatesCompleteReportWithRoughWarningAndOverrunCalculation() {
        Setlist setlist = new Setlist(1, "Festival Showcase", 6);
        // 3:30 (210s) + 3:40 (220s) = 7:10 (430s) -> +1:10 overrun vs 6:00 target
        setlist.addTrack(new Song(1, "Calm Intro", "Aria", 88, MusicalKey.C_MAJOR, 2, 210, "Ambient"));
        setlist.addTrack(new Song(2, "Laser Drop", "Volt", 140, MusicalKey.F_SHARP_MINOR, 10, 220, "EDM"));

        String report = reportService.generateReport(setlist);

        assertTrue(report.contains("Festival Showcase"));
        assertTrue(report.contains("Number of Songs   : 2"));
        assertTrue(report.contains("1. Calm Intro — Aria | 3:30"));
        assertTrue(report.contains("2. Laser Drop — Volt | 3:40"));
        assertTrue(report.contains("Total Runtime     : 7:10"));
        assertTrue(report.contains("Target Duration   : 6:00 (6 min)"));
        assertTrue(report.contains("+1:10 overrun"));
        assertTrue(report.contains("ROUGH JUMP"));
        assertTrue(report.contains("Stage time limit exceeded by 1:10"));
        assertTrue(report.contains("Rough transition #1 -> #2"));
        assertTrue(report.contains("MUSICAL FLOW SUMMARY"));
    }

    @Test
    void calculatesRemainingTimeAndShowsCleanWarningStatusWhenSmooth() {
        Setlist setlist = new Setlist(2, "Lounge Flow", 15);
        setlist.addTrack(new Song(1, "Warm Breeze", "Sol", 100, MusicalKey.C_MAJOR, 4, 240, "Chill"));
        setlist.addTrack(new Song(2, "Evening Tide", "Sol", 102, MusicalKey.A_MINOR, 5, 240, "Chill"));

        assertEquals(480, setlist.getTotalDurationSeconds());
        assertEquals(900, setlist.getTargetDurationSeconds());
        assertFalse(setlist.isOverrun());
        assertEquals("7:00 remaining", TimeFormatUtil.formatRemainingOrOverrun(
                setlist.getTargetDurationSeconds(), setlist.getTotalDurationSeconds()));

        String report = reportService.generateReport(setlist);
        assertTrue(report.contains("7:00 remaining"));
        assertTrue(report.contains("SMOOTH"));
        assertTrue(report.contains("No rough transitions or stage time overruns detected."));
    }

    @Test
    void exportsReadableTxtReportToFile(@TempDir Path tempDir) throws IOException {
        Setlist setlist = new Setlist(3, "Acoustic Night", 20);
        setlist.addTrack(new Song(1, "Open Strings", "Mila", 92, MusicalKey.G_MAJOR, 4, 200, "Acoustic"));
        setlist.addTrack(new Song(2, "Lanterns", "Mila", 96, MusicalKey.E_MINOR, 5, 210, "Acoustic"));

        Path outputFile = tempDir.resolve(reportService.suggestDefaultFileName(setlist));
        assertTrue(outputFile.getFileName().toString().endsWith(".txt"));

        reportService.exportReportToFile(setlist, outputFile);

        assertTrue(Files.exists(outputFile));
        String fileContent = Files.readString(outputFile, StandardCharsets.UTF_8);
        assertEquals(reportService.generateReport(setlist), fileContent);
    }

    @Test
    void handlesEmptyAndSingleSongReportsGracefully() {
        Setlist empty = new Setlist(4, "Blank Set", 30);
        String emptyReport = reportService.generateReport(empty);
        assertTrue(emptyReport.contains("Overall Smoothness: N/A"));
        assertTrue(emptyReport.contains("No tracks have been added"));

        Setlist single = new Setlist(5, "One Song", 10);
        single.addTrack(new Song(1, "Prelude", "Nora", 100, MusicalKey.D_MAJOR, 4, 180, ""));
        String singleReport = reportService.generateReport(single);
        assertTrue(singleReport.contains("Overall Smoothness: N/A"));
        assertTrue(singleReport.contains("Single-track setlist"));
    }
}
