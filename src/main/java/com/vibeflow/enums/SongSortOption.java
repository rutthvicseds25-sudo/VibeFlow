package com.vibeflow.enums;

/**
 * Supported sort orders for displaying songs in the Song Library.
 */
public enum SongSortOption {
    ID_ASC("Added Order"),
    TITLE_ASC("Title (A–Z)"),
    BPM_ASC("BPM (Low to High)"),
    BPM_DESC("BPM (High to Low)"),
    ENERGY_ASC("Energy (Low to High)"),
    ENERGY_DESC("Energy (High to Low)");

    private final String label;

    SongSortOption(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
