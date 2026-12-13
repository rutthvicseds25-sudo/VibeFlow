package com.vibeflow.enums;

/**
 * Classification label for a track-to-track transition score (0–100).
 */
public enum TransitionLabel {
    SMOOTH("SMOOTH"),
    MODERATE("MODERATE"),
    ROUGH_JUMP("ROUGH JUMP");

    private final String displayName;

    TransitionLabel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static TransitionLabel fromScore(int score) {
        if (score >= 80) {
            return SMOOTH;
        }
        if (score >= 50) {
            return MODERATE;
        }
        return ROUGH_JUMP;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
