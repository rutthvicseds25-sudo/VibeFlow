package com.vibeflow.model;

import com.vibeflow.enums.TransitionLabel;

/**
 * Immutable analysis result for a single consecutive song transition (FROM -> TO).
 */
public class TransitionResult {

    private final int positionIndex;
    private final Song fromSong;
    private final Song toSong;
    private final Double bpmDifference;
    private final Integer energyDifference;
    private final String keyCompatibility;
    private final double bpmScore;
    private final double energyScore;
    private final double keyScore;
    private final int finalScore;
    private final TransitionLabel label;
    private final String explanation;
    private final boolean estimated;

    public TransitionResult(
            int positionIndex,
            Song fromSong,
            Song toSong,
            Double bpmDifference,
            Integer energyDifference,
            String keyCompatibility,
            double bpmScore,
            double energyScore,
            double keyScore,
            int finalScore,
            TransitionLabel label,
            String explanation,
            boolean estimated) {
        this.positionIndex = positionIndex;
        this.fromSong = fromSong;
        this.toSong = toSong;
        this.bpmDifference = bpmDifference;
        this.energyDifference = energyDifference;
        this.keyCompatibility = keyCompatibility;
        this.bpmScore = bpmScore;
        this.energyScore = energyScore;
        this.keyScore = keyScore;
        this.finalScore = Math.max(0, Math.min(100, finalScore));
        this.label = label;
        this.explanation = explanation;
        this.estimated = estimated;
    }

    public int getPositionIndex() {
        return positionIndex;
    }

    public Song getFromSong() {
        return fromSong;
    }

    public Song getToSong() {
        return toSong;
    }

    public Double getBpmDifference() {
        return bpmDifference;
    }

    public Integer getEnergyDifference() {
        return energyDifference;
    }

    public String getKeyCompatibility() {
        return keyCompatibility;
    }

    public double getBpmScore() {
        return bpmScore;
    }

    public double getEnergyScore() {
        return energyScore;
    }

    public double getKeyScore() {
        return keyScore;
    }

    public int getFinalScore() {
        return finalScore;
    }

    public TransitionLabel getLabel() {
        return label;
    }

    public String getExplanation() {
        return explanation;
    }

    public boolean isEstimated() {
        return estimated;
    }

    public String getFormattedBpmDifference() {
        if (bpmDifference == null) {
            return "Unknown";
        }
        if (Math.abs(bpmDifference - Math.rint(bpmDifference)) < 0.001) {
            return String.format("%d BPM", (int) Math.rint(bpmDifference));
        }
        return String.format("%.1f BPM", bpmDifference);
    }

    public String getFormattedEnergyDifference() {
        if (energyDifference == null) {
            return "Unknown";
        }
        if (energyDifference == 0) {
            return "0 (steady)";
        }
        return (energyDifference > 0 ? "+" : "") + energyDifference;
    }
}
