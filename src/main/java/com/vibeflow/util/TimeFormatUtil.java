package com.vibeflow.util;

/**
 * Utility methods for formatting durations and time deltas cleanly.
 */
public final class TimeFormatUtil {

    private TimeFormatUtil() {
        // Utility class
    }

    /**
     * Formats non-negative seconds as MM:SS (e.g., 3:45 or 62:10).
     */
    public static String formatMinutesSeconds(int totalSeconds) {
        return formatMinutesSeconds((long) totalSeconds);
    }

    /**
     * Formats non-negative seconds as MM:SS without overflowing for aggregate runtimes.
     */
    public static String formatMinutesSeconds(long totalSeconds) {
        long safeSeconds = Math.max(0L, totalSeconds);
        long minutes = safeSeconds / 60;
        long seconds = safeSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    /**
     * Formats a signed time difference against a target duration.
     * Positive delta indicates remaining time; negative delta indicates overrun.
     */
    public static String formatRemainingOrOverrun(int targetSeconds, int actualSeconds) {
        int delta = targetSeconds - actualSeconds;
        if (delta >= 0) {
            return formatMinutesSeconds(delta) + " remaining";
        }
        return "+" + formatMinutesSeconds(Math.abs(delta)) + " overrun";
    }
}
