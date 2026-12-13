package com.vibeflow.model;

import com.vibeflow.enums.TransitionLabel;

import java.util.Collections;
import java.util.List;

/**
 * Aggregated transition analysis result for an entire setlist.
 */
public class SetlistAnalysis {

    private final Setlist setlist;
    private final List<TransitionResult> transitions;
    private final Integer overallSmoothnessScore;
    private final int smoothCount;
    private final int moderateCount;
    private final int roughJumpCount;
    private final int estimatedCount;
    private final String summaryMessage;

    public SetlistAnalysis(
            Setlist setlist,
            List<TransitionResult> transitions,
            Integer overallSmoothnessScore,
            int smoothCount,
            int moderateCount,
            int roughJumpCount,
            int estimatedCount,
            String summaryMessage) {
        this.setlist = setlist;
        this.transitions = transitions == null
                ? List.of()
                : Collections.unmodifiableList(transitions);
        this.overallSmoothnessScore = overallSmoothnessScore;
        this.smoothCount = smoothCount;
        this.moderateCount = moderateCount;
        this.roughJumpCount = roughJumpCount;
        this.estimatedCount = estimatedCount;
        this.summaryMessage = summaryMessage;
    }

    public Setlist getSetlist() {
        return setlist;
    }

    public List<TransitionResult> getTransitions() {
        return transitions;
    }

    public Integer getOverallSmoothnessScore() {
        return overallSmoothnessScore;
    }

    public boolean hasTransitions() {
        return !transitions.isEmpty();
    }

    public TransitionLabel getOverallLabel() {
        if (overallSmoothnessScore == null) {
            return null;
        }
        return TransitionLabel.fromScore(overallSmoothnessScore);
    }

    public int getSmoothCount() {
        return smoothCount;
    }

    public int getModerateCount() {
        return moderateCount;
    }

    public int getRoughJumpCount() {
        return roughJumpCount;
    }

    public int getEstimatedCount() {
        return estimatedCount;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }
}
