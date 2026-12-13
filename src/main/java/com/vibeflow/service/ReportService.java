package com.vibeflow.service;

import com.vibeflow.enums.TransitionLabel;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.model.Song;
import com.vibeflow.model.TransitionResult;
import com.vibeflow.util.TimeFormatUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Generates structured plain-text setlist flow reports and exports them to {@code .txt} files.
 */
public class ReportService {

    private final TransitionAnalyzer transitionAnalyzer;

    public ReportService(TransitionAnalyzer transitionAnalyzer) {
        this.transitionAnalyzer = Objects.requireNonNull(transitionAnalyzer, "TransitionAnalyzer is required.");
    }

    /**
     * Generates a complete, readable plain-text report for the given setlist.
     */
    public String generateReport(Setlist setlist) {
        if (setlist == null) {
            return "No setlist selected.\nPlease create or select a setlist in My Setlists to generate a report.";
        }

        SetlistAnalysis analysis = transitionAnalyzer.analyzeSetlist(setlist);
        List<Song> tracks = setlist.getTracks();

        StringBuilder sb = new StringBuilder();
        sb.append("====================================================================\n");
        sb.append("                     VIBEFLOW SETLIST FLOW REPORT                   \n");
        sb.append("====================================================================\n\n");

        // 1. Setlist Overview & Timing
        sb.append("SETLIST OVERVIEW\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append("Setlist Name      : ").append(setlist.getName()).append('\n');
        sb.append("Number of Songs   : ").append(tracks.size()).append('\n');
        sb.append("Total Runtime     : ").append(setlist.getFormattedTotalDuration()).append('\n');
        sb.append("Target Duration   : ").append(setlist.getFormattedTargetDuration())
                .append(" (").append(setlist.getTargetDurationMinutes()).append(" min)\n");
        sb.append("Time Status       : ").append(TimeFormatUtil.formatRemainingOrOverrun(
                setlist.getTargetDurationSeconds(),
                setlist.getTotalDurationSeconds()
        )).append('\n');
        if (analysis.getOverallSmoothnessScore() != null) {
            sb.append("Overall Smoothness: ")
                    .append(analysis.getOverallSmoothnessScore())
                    .append(" / 100 (")
                    .append(analysis.getOverallLabel().getDisplayName())
                    .append(")\n");
        } else {
            sb.append("Overall Smoothness: N/A (requires at least 2 songs)\n");
        }
        sb.append('\n');

        // 2. Ordered Song Sequence
        sb.append("ORDERED TRACKLIST\n");
        sb.append("--------------------------------------------------------------------\n");
        if (tracks.isEmpty()) {
            sb.append("No tracks have been added to this setlist.\n");
        } else {
            for (int i = 0; i < tracks.size(); i++) {
                Song song = tracks.get(i);
                if (song == null) {
                    sb.append(String.format("%2d. [Missing Track Entry]%n", i + 1));
                    continue;
                }
                String title = (song.getTitle() == null || song.getTitle().isBlank()) ? "Untitled Track" : song.getTitle();
                String artist = (song.getArtist() == null || song.getArtist().isBlank()) ? "Unknown Artist" : song.getArtist();
                String keyName = (song.getMusicalKey() == null) ? "Unknown Key" : song.getMusicalKey().getDisplayName();
                sb.append(String.format(
                        "%2d. %s — %s | %s | %s BPM | %s | Energy %d/10%n",
                        i + 1,
                        title,
                        artist,
                        song.getFormattedDuration(),
                        song.getFormattedBpm(),
                        keyName,
                        song.getEnergyLevel()
                ));
            }
        }
        sb.append('\n');

        // 3. Individual Transition Analysis
        sb.append("TRANSITION BREAKDOWN\n");
        sb.append("--------------------------------------------------------------------\n");
        List<TransitionResult> transitions = analysis.getTransitions();
        if (transitions.isEmpty()) {
            sb.append("At least 2 songs are needed to evaluate transitions.\n");
        } else {
            for (TransitionResult tr : transitions) {
                String fromTitle = safeTitle(tr.getFromSong());
                String toTitle = safeTitle(tr.getToSong());
                sb.append(String.format(
                        "#%d -> #%d: \"%s\" -> \"%s\"%n",
                        tr.getPositionIndex(),
                        tr.getPositionIndex() + 1,
                        fromTitle,
                        toTitle
                ));
                sb.append(String.format(
                        "   Score: %d / 100 [%s] | BPM Diff: %s | Energy: %s | Key: %s%n",
                        tr.getFinalScore(),
                        tr.getLabel().getDisplayName(),
                        tr.getFormattedBpmDifference(),
                        tr.getFormattedEnergyDifference(),
                        tr.getKeyCompatibility()
                ));
                sb.append("   Notes: ").append(tr.getExplanation()).append("\n\n");
            }
        }
        if (transitions.isEmpty()) {
            sb.append('\n');
        }

        // 4. Warnings Section (Rough Jumps & Stage Time Overrun)
        sb.append("WARNINGS\n");
        sb.append("--------------------------------------------------------------------\n");
        List<String> warnings = collectWarnings(setlist, transitions);
        if (warnings.isEmpty()) {
            sb.append("No rough transitions or stage time overruns detected.\n");
        } else {
            for (String warning : warnings) {
                sb.append("! ").append(warning).append('\n');
            }
        }
        sb.append('\n');

        // 5. Musical Flow Summary
        sb.append("MUSICAL FLOW SUMMARY\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append(buildMusicalFlowSummary(setlist, analysis, tracks)).append('\n');
        sb.append("====================================================================\n");

        return sb.toString();
    }

    /**
     * Exports the generated plain-text report to the specified {@code .txt} file path.
     */
    public void exportReportToFile(Setlist setlist, Path outputPath) throws IOException {
        Objects.requireNonNull(setlist, "Setlist cannot be null.");
        Objects.requireNonNull(outputPath, "Output file path cannot be null.");
        String reportContent = generateReport(setlist);
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputPath, reportContent, StandardCharsets.UTF_8);
    }

    /**
     * Builds a clean default filename for saving a setlist report.
     */
    public String suggestDefaultFileName(Setlist setlist) {
        if (setlist == null || setlist.getName() == null || setlist.getName().isBlank()) {
            return "vibeflow-report.txt";
        }
        String slug = setlist.getName()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "setlist";
        }
        return "vibeflow-" + slug + "-report.txt";
    }

    private List<String> collectWarnings(Setlist setlist, List<TransitionResult> transitions) {
        List<String> warnings = new ArrayList<>();
        if (setlist.isOverrun()) {
            int overrunSeconds = setlist.getTotalDurationSeconds() - setlist.getTargetDurationSeconds();
            warnings.add("Stage time limit exceeded by "
                    + TimeFormatUtil.formatMinutesSeconds(overrunSeconds)
                    + " (Total " + setlist.getFormattedTotalDuration()
                    + " vs. Target " + setlist.getFormattedTargetDuration() + ").");
        }

        for (TransitionResult tr : transitions) {
            if (tr.getLabel() == TransitionLabel.ROUGH_JUMP) {
                warnings.add(String.format(
                        "Rough transition #%d -> #%d (\"%s\" -> \"%s\", Score %d/100): %s",
                        tr.getPositionIndex(),
                        tr.getPositionIndex() + 1,
                        safeTitle(tr.getFromSong()),
                        safeTitle(tr.getToSong()),
                        tr.getFinalScore(),
                        tr.getExplanation()
                ));
            }
        }
        return warnings;
    }

    private String buildMusicalFlowSummary(Setlist setlist, SetlistAnalysis analysis, List<Song> tracks) {
        if (tracks.isEmpty()) {
            return "The setlist is currently empty. Add songs from the Song Library to build a flow profile.";
        }
        if (tracks.size() == 1) {
            Song only = tracks.get(0);
            return "Single-track setlist starting with \"" + safeTitle(only)
                    + "\". Add more tracks to evaluate transitions and energy progression.";
        }

        double minBpm = Double.MAX_VALUE;
        double maxBpm = Double.MIN_VALUE;
        int minEnergy = Integer.MAX_VALUE;
        int maxEnergy = Integer.MIN_VALUE;
        boolean hasValidBpm = false;
        boolean hasValidEnergy = false;

        for (Song song : tracks) {
            if (song == null) {
                continue;
            }
            if (song.getBpm() > 0 && !Double.isNaN(song.getBpm()) && !Double.isInfinite(song.getBpm())) {
                hasValidBpm = true;
                minBpm = Math.min(minBpm, song.getBpm());
                maxBpm = Math.max(maxBpm, song.getBpm());
            }
            if (song.getEnergyLevel() >= Song.MIN_ENERGY && song.getEnergyLevel() <= Song.MAX_ENERGY) {
                hasValidEnergy = true;
                minEnergy = Math.min(minEnergy, song.getEnergyLevel());
                maxEnergy = Math.max(maxEnergy, song.getEnergyLevel());
            }
        }

        StringBuilder summary = new StringBuilder();
        summary.append(analysis.getSummaryMessage()).append('\n');
        if (hasValidBpm) {
            summary.append(String.format("Tempo spans %.0f–%.0f BPM", minBpm, maxBpm));
            if (hasValidEnergy) {
                summary.append(String.format(" with energy levels ranging from %d to %d (out of 10).", minEnergy, maxEnergy));
            } else {
                summary.append('.');
            }
            summary.append('\n');
        } else if (hasValidEnergy) {
            summary.append(String.format("Energy levels range from %d to %d (out of 10).%n", minEnergy, maxEnergy));
        }

        if (analysis.getRoughJumpCount() == 0 && !setlist.isOverrun()) {
            summary.append("This setlist maintains steady transitions and fits within its target stage duration.");
        } else if (analysis.getRoughJumpCount() > 0) {
            summary.append("Consider adjusting the track order or inserting a bridge song around the rough transition(s).");
        } else {
            summary.append("Transitions flow well, though total runtime exceeds the target stage limit.");
        }
        return summary.toString();
    }

    private static String safeTitle(Song song) {
        if (song == null || song.getTitle() == null || song.getTitle().isBlank()) {
            return "Untitled Track";
        }
        return song.getTitle();
    }
}
