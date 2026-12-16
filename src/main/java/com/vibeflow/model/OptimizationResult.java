package com.vibeflow.model;

import java.util.Collections;
import java.util.List;

/**
 * Result of running the greedy nearest-neighbour setlist optimizer.
 * Holds both the original and optimized sequences so the user can compare
 * smoothness scores and choose whether to accept or reject the suggestion.
 */
public class OptimizationResult {

    private final Setlist setlist;
    private final List<Song> originalOrder;
    private final List<Song> optimizedOrder;
    private final SetlistAnalysis originalAnalysis;
    private final SetlistAnalysis optimizedAnalysis;
    private final Song openingSong;
    private final boolean improved;
    private final int scoreDelta;
    private final String summaryMessage;

    public OptimizationResult(
            Setlist setlist,
            List<Song> originalOrder,
            List<Song> optimizedOrder,
            SetlistAnalysis originalAnalysis,
            SetlistAnalysis optimizedAnalysis,
            Song openingSong,
            boolean improved,
            int scoreDelta,
            String summaryMessage) {
        this.setlist = setlist;
        this.originalOrder = originalOrder == null ? List.of() : Collections.unmodifiableList(originalOrder);
        this.optimizedOrder = optimizedOrder == null ? List.of() : Collections.unmodifiableList(optimizedOrder);
        this.originalAnalysis = originalAnalysis;
        this.optimizedAnalysis = optimizedAnalysis;
        this.openingSong = openingSong;
        this.improved = improved;
        this.scoreDelta = scoreDelta;
        this.summaryMessage = summaryMessage;
    }

    public Setlist getSetlist() {
        return setlist;
    }

    public List<Song> getOriginalOrder() {
        return originalOrder;
    }

    public List<Song> getOptimizedOrder() {
        return optimizedOrder;
    }

    public SetlistAnalysis getOriginalAnalysis() {
        return originalAnalysis;
    }

    public SetlistAnalysis getOptimizedAnalysis() {
        return optimizedAnalysis;
    }

    public Song getOpeningSong() {
        return openingSong;
    }

    public boolean isImproved() {
        return improved;
    }

    public int getScoreDelta() {
        return scoreDelta;
    }

    public String getSummaryMessage() {
        return summaryMessage;
    }
}
