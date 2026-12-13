package com.vibeflow.service;

import com.vibeflow.enums.MusicalKey;
import com.vibeflow.enums.TransitionLabel;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.model.Song;
import com.vibeflow.model.TransitionResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Analyzes consecutive track transitions in a setlist using three weighted factors:
 * <ul>
 *   <li><b>BPM compatibility (40%)</b>: {@code clamp(100 - |bpm2 - bpm1| * 3.0, 0, 100)}</li>
 *   <li><b>Energy continuity (35%)</b>: {@code clamp(100 - |energy2 - energy1| * 15.0, 0, 100)}</li>
 *   <li><b>Musical key compatibility (25%)</b>: simplified circle-of-fifths / major-minor mapping</li>
 * </ul>
 * <p>
 * Note: Musical key scoring is an educational compatibility mapping rather than
 * full professional harmonic mixing analysis. Missing or invalid metadata is handled
 * gracefully using neutral sub-scores and flagged as estimated.
 */
public class TransitionAnalyzer {

    public static final double WEIGHT_BPM = 0.40;
    public static final double WEIGHT_ENERGY = 0.35;
    public static final double WEIGHT_KEY = 0.25;

    private static final double NEUTRAL_ESTIMATE_SCORE = 50.0;

    /**
     * Analyzes all consecutive pairs of songs in the given setlist.
     */
    public SetlistAnalysis analyzeSetlist(Setlist setlist) {
        if (setlist == null) {
            return new SetlistAnalysis(
                    null,
                    List.of(),
                    null,
                    0, 0, 0, 0,
                    "Select a setlist to analyze its track-to-track flow."
            );
        }

        List<Song> tracks = setlist.getTracks();
        if (tracks.isEmpty()) {
            return new SetlistAnalysis(
                    setlist,
                    List.of(),
                    null,
                    0, 0, 0, 0,
                    "This setlist has no songs yet. Add at least 2 tracks to analyze transitions."
            );
        }

        if (tracks.size() < 2) {
            return new SetlistAnalysis(
                    setlist,
                    List.of(),
                    null,
                    0, 0, 0, 0,
                    "Only 1 song in setlist. Add at least one more song to analyze transitions."
            );
        }

        List<TransitionResult> results = new ArrayList<>(tracks.size() - 1);
        int scoreSum = 0;
        int smoothCount = 0;
        int moderateCount = 0;
        int roughJumpCount = 0;
        int estimatedCount = 0;

        for (int i = 0; i < tracks.size() - 1; i++) {
            TransitionResult tr = analyzeTransition(i + 1, tracks.get(i), tracks.get(i + 1));
            results.add(tr);
            scoreSum += tr.getFinalScore();

            switch (tr.getLabel()) {
                case SMOOTH -> smoothCount++;
                case MODERATE -> moderateCount++;
                case ROUGH_JUMP -> roughJumpCount++;
            }
            if (tr.isEstimated()) {
                estimatedCount++;
            }
        }

        int overallScore = clampScore((int) Math.round(scoreSum / (double) results.size()));
        String summary = buildSetlistSummary(overallScore, smoothCount, moderateCount, roughJumpCount, estimatedCount);

        return new SetlistAnalysis(
                setlist,
                results,
                overallScore,
                smoothCount,
                moderateCount,
                roughJumpCount,
                estimatedCount,
                summary
        );
    }

    /**
     * Analyzes a single consecutive transition between {@code fromSong} and {@code toSong}.
     */
    public TransitionResult analyzeTransition(int positionIndex, Song fromSong, Song toSong) {
        if (fromSong == null || toSong == null) {
            return new TransitionResult(
                    positionIndex,
                    fromSong,
                    toSong,
                    null,
                    null,
                    "Unknown (Estimated)",
                    NEUTRAL_ESTIMATE_SCORE,
                    NEUTRAL_ESTIMATE_SCORE,
                    NEUTRAL_ESTIMATE_SCORE,
                    50,
                    TransitionLabel.MODERATE,
                    "Estimated score: one or more track entries are missing.",
                    true
            );
        }

        List<String> missingFields = new ArrayList<>();

        // 1. BPM compatibility (40%)
        Double bpmDiff = null;
        double bpmScore;
        if (isValidBpm(fromSong.getBpm()) && isValidBpm(toSong.getBpm())) {
            bpmDiff = Math.abs(toSong.getBpm() - fromSong.getBpm());
            bpmScore = clampDouble(100.0 - (bpmDiff * 3.0));
        } else {
            bpmScore = NEUTRAL_ESTIMATE_SCORE;
            missingFields.add("BPM");
        }

        // 2. Energy continuity (35%)
        Integer energyDiff = null;
        double energyScore;
        if (isValidEnergy(fromSong.getEnergyLevel()) && isValidEnergy(toSong.getEnergyLevel())) {
            energyDiff = toSong.getEnergyLevel() - fromSong.getEnergyLevel();
            energyScore = clampDouble(100.0 - (Math.abs(energyDiff) * 15.0));
        } else {
            energyScore = NEUTRAL_ESTIMATE_SCORE;
            missingFields.add("energy level");
        }

        // 3. Musical key compatibility (25%)
        KeyAssessment keyAssessment = evaluateKeyCompatibility(fromSong.getMusicalKey(), toSong.getMusicalKey());
        if (keyAssessment.estimated) {
            missingFields.add("musical key");
        }

        boolean estimated = !missingFields.isEmpty();
        double weighted = (WEIGHT_BPM * bpmScore)
                + (WEIGHT_ENERGY * energyScore)
                + (WEIGHT_KEY * keyAssessment.score);
        int finalScore = clampScore((int) Math.round(weighted));
        TransitionLabel label = TransitionLabel.fromScore(finalScore);

        String explanation = buildTransitionExplanation(
                bpmDiff,
                energyDiff,
                keyAssessment,
                missingFields
        );

        return new TransitionResult(
                positionIndex,
                fromSong,
                toSong,
                bpmDiff,
                energyDiff,
                keyAssessment.label,
                bpmScore,
                energyScore,
                keyAssessment.score,
                finalScore,
                label,
                explanation,
                estimated
        );
    }

    private KeyAssessment evaluateKeyCompatibility(MusicalKey fromKey, MusicalKey toKey) {
        if (fromKey == null || toKey == null) {
            return new KeyAssessment(NEUTRAL_ESTIMATE_SCORE, "Unknown (Estimated)", true);
        }
        if (fromKey == toKey) {
            return new KeyAssessment(100.0, "Identical Key", false);
        }

        CamelotPosition pos1 = parseCamelot(fromKey);
        CamelotPosition pos2 = parseCamelot(toKey);
        if (pos1 == null || pos2 == null) {
            return new KeyAssessment(NEUTRAL_ESTIMATE_SCORE, "Unknown (Estimated)", true);
        }

        int rawDist = Math.abs(pos1.number - pos2.number);
        int circleDist = Math.min(rawDist, 12 - rawDist);
        boolean sameMode = (pos1.mode == pos2.mode);

        // Relative Major / Minor (same Camelot number, opposite mode, e.g., C Major 8B <-> A Minor 8A)
        if (circleDist == 0 && !sameMode) {
            return new KeyAssessment(90.0, "Relative Major/Minor", false);
        }
        // Adjacent fifth (distance 1 on same mode, e.g., C Major <-> G Major or F Major)
        if (circleDist == 1 && sameMode) {
            return new KeyAssessment(82.0, "Adjacent Fifth", false);
        }
        // Parallel Major / Minor (same tonic root name, e.g., C Major <-> C Minor)
        if (sameTonicRoot(fromKey, toKey)) {
            return new KeyAssessment(62.0, "Parallel Major/Minor", false);
        }
        // Moderately close: two steps on same ring or one step across modes
        if ((circleDist == 2 && sameMode) || (circleDist == 1)) {
            return new KeyAssessment(60.0, "Moderately Compatible", false);
        }

        return new KeyAssessment(20.0, "Distant / Clashing", false);
    }

    private String buildTransitionExplanation(
            Double bpmDiff,
            Integer energyDiff,
            KeyAssessment keyAssessment,
            List<String> missingFields) {
        StringBuilder sb = new StringBuilder();

        // BPM explanation
        if (bpmDiff == null) {
            sb.append("Tempo difference could not be measured (missing BPM). ");
        } else if (bpmDiff == 0.0) {
            sb.append("Exact BPM match (0 BPM gap). ");
        } else if (bpmDiff <= 5.0) {
            sb.append(String.format("Tight tempo match (%s BPM diff). ", formatNumber(bpmDiff)));
        } else if (bpmDiff <= 12.0) {
            sb.append(String.format("Moderate tempo shift (%s BPM diff). ", formatNumber(bpmDiff)));
        } else {
            sb.append(String.format("Large tempo gap (%s BPM diff). ", formatNumber(bpmDiff)));
        }

        // Energy explanation
        if (energyDiff == null) {
            sb.append("Energy progression is unknown. ");
        } else {
            int absEnergy = Math.abs(energyDiff);
            if (absEnergy == 0) {
                sb.append("Steady energy level (0 change). ");
            } else if (absEnergy <= 2) {
                sb.append(energyDiff > 0 ? "Gradual energy lift (+" : "Gentle energy ease (")
                        .append(energyDiff)
                        .append("). ");
            } else if (absEnergy == 3) {
                sb.append(energyDiff > 0 ? "Noticeable energy boost (+" : "Noticeable energy dip (")
                        .append(energyDiff)
                        .append("). ");
            } else {
                sb.append(energyDiff > 0 ? "Abrupt energy spike (+" : "Abrupt energy drop (")
                        .append(energyDiff)
                        .append("). ");
            }
        }

        // Key explanation
        sb.append("Key relation: ").append(keyAssessment.label).append('.');

        if (!missingFields.isEmpty()) {
            sb.append(" [Estimated due to missing: ")
                    .append(String.join(", ", missingFields))
                    .append("]");
        }

        return sb.toString().trim();
    }

    private String buildSetlistSummary(
            int overallScore,
            int smoothCount,
            int moderateCount,
            int roughJumpCount,
            int estimatedCount) {
        TransitionLabel overallLabel = TransitionLabel.fromScore(overallScore);
        StringBuilder sb = new StringBuilder();
        sb.append("Overall flow is ").append(overallLabel.getDisplayName())
                .append(" (").append(overallScore).append("/100): ")
                .append(smoothCount).append(" smooth, ")
                .append(moderateCount).append(" moderate, ")
                .append(roughJumpCount).append(" rough jump");
        if (roughJumpCount != 1) {
            sb.append('s');
        }
        sb.append('.');
        if (estimatedCount > 0) {
            sb.append(" (").append(estimatedCount).append(" estimated from incomplete metadata)");
        }
        return sb.toString();
    }

    private static boolean isValidBpm(double bpm) {
        return !Double.isNaN(bpm) && !Double.isInfinite(bpm) && bpm > 0;
    }

    private static boolean isValidEnergy(int energyLevel) {
        return energyLevel >= Song.MIN_ENERGY && energyLevel <= Song.MAX_ENERGY;
    }

    private static CamelotPosition parseCamelot(MusicalKey key) {
        String code = key.getCamelotCode();
        if (code == null || code.length() < 2) {
            return null;
        }
        try {
            char mode = code.charAt(code.length() - 1);
            int num = Integer.parseInt(code.substring(0, code.length() - 1));
            return new CamelotPosition(num, mode);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean sameTonicRoot(MusicalKey k1, MusicalKey k2) {
        String n1 = k1.getDisplayName();
        String n2 = k2.getDisplayName();
        String root1 = n1.split("\\s+")[0];
        String root2 = n2.split("\\s+")[0];
        return root1.equalsIgnoreCase(root2);
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.001) {
            return String.valueOf((int) Math.rint(value));
        }
        return String.format("%.1f", value);
    }

    private static double clampDouble(double value) {
        return Math.max(0.0, Math.min(100.0, value));
    }

    private static int clampScore(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private record CamelotPosition(int number, char mode) {
    }

    private record KeyAssessment(double score, String label, boolean estimated) {
    }
}
