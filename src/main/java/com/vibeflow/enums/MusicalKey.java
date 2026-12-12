package com.vibeflow.enums;

/**
 * Standard 24 major and minor musical keys with Camelot wheel codes
 * to support both Stage 2 catalog entry and Stage 3 harmonic compatibility scoring.
 */
public enum MusicalKey {
    C_MAJOR("C Major", "8B"),
    G_MAJOR("G Major", "9B"),
    D_MAJOR("D Major", "10B"),
    A_MAJOR("A Major", "11B"),
    E_MAJOR("E Major", "12B"),
    B_MAJOR("B Major", "1B"),
    F_SHARP_MAJOR("F# Major", "2B"),
    D_FLAT_MAJOR("Db Major", "3B"),
    A_FLAT_MAJOR("Ab Major", "4B"),
    E_FLAT_MAJOR("Eb Major", "5B"),
    B_FLAT_MAJOR("Bb Major", "6B"),
    F_MAJOR("F Major", "7B"),

    A_MINOR("A Minor", "8A"),
    E_MINOR("E Minor", "9A"),
    B_MINOR("B Minor", "10A"),
    F_SHARP_MINOR("F# Minor", "11A"),
    C_SHARP_MINOR("C# Minor", "12A"),
    G_SHARP_MINOR("G# Minor", "1A"),
    E_FLAT_MINOR("Eb Minor", "2A"),
    B_FLAT_MINOR("Bb Minor", "3A"),
    F_MINOR("F Minor", "4A"),
    C_MINOR("C Minor", "5A"),
    G_MINOR("G Minor", "6A"),
    D_MINOR("D Minor", "7A");

    private final String displayName;
    private final String camelotCode;

    MusicalKey(String displayName, String camelotCode) {
        this.displayName = displayName;
        this.camelotCode = camelotCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCamelotCode() {
        return camelotCode;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
