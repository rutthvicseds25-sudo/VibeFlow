package com.vibeflow.engine;

import com.vibeflow.model.OptimizationResult;
import com.vibeflow.model.Setlist;
import com.vibeflow.model.SetlistAnalysis;
import com.vibeflow.model.Song;
import com.vibeflow.model.TransitionResult;
import com.vibeflow.service.TransitionAnalyzer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Automatic Setlist Optimizer using a greedy nearest-neighbour algorithm.
 * <p>
 * Starting from either a user-selected opening song or the lowest-energy track,
 * each next song is chosen by picking the remaining track with the highest
 * transition score from the current song. The original setlist is never modified
 * during optimization; callers decide whether to accept or reject the result.
 */
public class SetlistOptimizer {

    private final TransitionAnalyzer transitionAnalyzer;

    public SetlistOptimizer(TransitionAnalyzer transitionAnalyzer) {
        this.transitionAnalyzer = Objects.requireNonNull(transitionAnalyzer, "TransitionAnalyzer is required.");
    }

    /**
     * Optimizes the track order for {@code setlist} starting from the lowest-energy song.
     */
    public OptimizationResult optimize(Setlist setlist) {
        return optimize(setlist, null);
    }

    /**
     * Optimizes the track order for {@code setlist} starting from {@code preferredOpeningSong}
     * (or the lowest-energy song if {@code preferredOpeningSong} is {@code null}).
     */
    public OptimizationResult optimize(Setlist setlist, Song preferredOpeningSong) {
        if (setlist == null) {
            return new OptimizationResult(
                    null,
                    List.of(),
                    List.of(),
                    transitionAnalyzer.analyzeSetlist(null),
                    transitionAnalyzer.analyzeSetlist(null),
                    null,
                    false,
                    0,
                    "Select a setlist to optimize."
            );
        }

        List<Song> originalOrder = deduplicateTracks(setlist.getTracks());
        SetlistAnalysis originalAnalysis = analyzeSnapshot(setlist, originalOrder);

        if (originalOrder.size() < 2) {
            Song singleOpener = originalOrder.isEmpty() ? null : originalOrder.get(0);
            return new OptimizationResult(
                    setlist,
                    originalOrder,
                    originalOrder,
                    originalAnalysis,
                    originalAnalysis,
                    singleOpener,
                    false,
                    0,
                    "Add at least 2 songs to this setlist to run automatic optimization."
            );
        }

        Song opener = resolveOpeningSong(originalOrder, preferredOpeningSong);
        List<Song> remaining = new ArrayList<>(originalOrder);
        remaining.removeIf(song -> song.getId() == opener.getId());

        List<Song> optimizedOrder = new ArrayList<>(originalOrder.size());
        optimizedOrder.add(opener);

        Song current = opener;
        int position = 1;
        while (!remaining.isEmpty()) {
            Song bestCandidate = selectBestNextSong(position, current, remaining);
            optimizedOrder.add(bestCandidate);
            remaining.remove(bestCandidate);
            current = bestCandidate;
            position++;
        }

        SetlistAnalysis optimizedAnalysis = analyzeSnapshot(setlist, optimizedOrder);

        int origScore = originalAnalysis.getOverallSmoothnessScore() == null
                ? 0 : originalAnalysis.getOverallSmoothnessScore();
        int optScore = optimizedAnalysis.getOverallSmoothnessScore() == null
                ? 0 : optimizedAnalysis.getOverallSmoothnessScore();
        int delta = optScore - origScore;

        boolean orderChanged = !sameSongIdSequence(originalOrder, optimizedOrder);
        boolean improved = (delta > 0)
                || (delta == 0 && optimizedAnalysis.getRoughJumpCount() < originalAnalysis.getRoughJumpCount());

        String summary;
        if (!orderChanged) {
            summary = String.format(
                    "Setlist is already in the optimal greedy order (Smoothness: %d/100).",
                    origScore
            );
        } else if (improved) {
            summary = String.format(
                    "Flow improved from %d/100 to %d/100 (+%d pts) starting with \"%s\".",
                    origScore, optScore, delta, opener.getTitle()
            );
        } else if (delta == 0) {
            summary = String.format(
                    "Optimized sequence matches original smoothness (%d/100) starting with \"%s\".",
                    optScore, opener.getTitle()
            );
        } else {
            summary = String.format(
                    "Greedy order scored %d/100 vs. original %d/100 (%d pts). Keeping original is recommended.",
                    optScore, origScore, delta
            );
        }

        return new OptimizationResult(
                setlist,
                originalOrder,
                optimizedOrder,
                originalAnalysis,
                optimizedAnalysis,
                opener,
                improved,
                delta,
                summary
        );
    }

    private Song selectBestNextSong(int position, Song current, List<Song> candidates) {
        Song bestSong = candidates.get(0);
        TransitionResult bestResult = transitionAnalyzer.analyzeTransition(position, current, bestSong);
        double bestExactWeighted = exactWeightedScore(bestResult);

        for (int i = 1; i < candidates.size(); i++) {
            Song candidate = candidates.get(i);
            TransitionResult candidateResult = transitionAnalyzer.analyzeTransition(position, current, candidate);
            double candidateExactWeighted = exactWeightedScore(candidateResult);

            if (candidateResult.getFinalScore() > bestResult.getFinalScore()) {
                bestSong = candidate;
                bestResult = candidateResult;
                bestExactWeighted = candidateExactWeighted;
            } else if (candidateResult.getFinalScore() == bestResult.getFinalScore()) {
                if (candidateExactWeighted > bestExactWeighted + 1e-6) {
                    bestSong = candidate;
                    bestResult = candidateResult;
                    bestExactWeighted = candidateExactWeighted;
                } else if (Math.abs(candidateExactWeighted - bestExactWeighted) <= 1e-6
                        && isSmallerBpmGap(candidateResult, bestResult)) {
                    bestSong = candidate;
                    bestResult = candidateResult;
                    bestExactWeighted = candidateExactWeighted;
                }
            }
        }
        return bestSong;
    }

    private static double exactWeightedScore(TransitionResult tr) {
        return (TransitionAnalyzer.WEIGHT_BPM * tr.getBpmScore())
                + (TransitionAnalyzer.WEIGHT_ENERGY * tr.getEnergyScore())
                + (TransitionAnalyzer.WEIGHT_KEY * tr.getKeyScore());
    }

    private static boolean isSmallerBpmGap(TransitionResult a, TransitionResult b) {
        if (a.getBpmDifference() == null || b.getBpmDifference() == null) {
            return false;
        }
        return a.getBpmDifference() < b.getBpmDifference();
    }

    private static Song resolveOpeningSong(List<Song> tracks, Song preferredOpeningSong) {
        if (preferredOpeningSong != null) {
            for (Song track : tracks) {
                if (track.getId() == preferredOpeningSong.getId()) {
                    return track;
                }
            }
        }
        Song lowestEnergy = tracks.get(0);
        for (int i = 1; i < tracks.size(); i++) {
            Song candidate = tracks.get(i);
            if (candidate.getEnergyLevel() < lowestEnergy.getEnergyLevel()) {
                lowestEnergy = candidate;
            } else if (candidate.getEnergyLevel() == lowestEnergy.getEnergyLevel()
                    && candidate.getBpm() < lowestEnergy.getBpm()) {
                lowestEnergy = candidate;
            }
        }
        return lowestEnergy;
    }

    private static List<Song> deduplicateTracks(List<Song> tracks) {
        List<Song> unique = new ArrayList<>();
        Set<Integer> seenIds = new LinkedHashSet<>();
        for (Song song : tracks) {
            if (song != null && seenIds.add(song.getId())) {
                unique.add(song);
            }
        }
        return unique;
    }

    private SetlistAnalysis analyzeSnapshot(Setlist source, List<Song> orderedTracks) {
        Setlist snapshot = new Setlist(source.getId(), source.getName(), source.getTargetDurationMinutes());
        snapshot.setTracks(orderedTracks);
        return transitionAnalyzer.analyzeSetlist(snapshot);
    }

    private static boolean sameSongIdSequence(List<Song> a, List<Song> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i).getId() != b.get(i).getId()) {
                return false;
            }
        }
        return true;
    }
}
