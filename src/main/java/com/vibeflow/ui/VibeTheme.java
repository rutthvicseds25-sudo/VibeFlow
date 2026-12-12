package com.vibeflow.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized design tokens (colors, typography, and spacing) for VibeFlow.
 * Ensures visual consistency across all Swing screens and components.
 */
public final class VibeTheme {

    // Warm ivory and off-white surfaces
    public static final Color BG_CANVAS = new Color(0xFA, 0xF8, 0xF4);
    public static final Color BG_SIDEBAR = new Color(0xF3, 0xEF, 0xE6);
    public static final Color BG_CARD = new Color(0xFF, 0xFE, 0xFB);
    public static final Color BG_SUBTLE = new Color(0xF6, 0xF3, 0xEC);

    // Primary accent: muted lavender
    public static final Color ACCENT_LAVENDER = new Color(0x88, 0x76, 0xB3);
    public static final Color ACCENT_LAVENDER_HOVER = new Color(0x76, 0x64, 0xA2);
    public static final Color ACCENT_LAVENDER_SOFT = new Color(0xEE, 0xEA, 0xF7);

    // Secondary accents: subtle dusty pink & sage green
    public static final Color ACCENT_PINK = new Color(0xC6, 0x8B, 0x9C);
    public static final Color ACCENT_PINK_SOFT = new Color(0xF7, 0xEC, 0xEF);
    public static final Color ACCENT_SAGE = new Color(0x7A, 0x9B, 0x82);
    public static final Color ACCENT_SAGE_SOFT = new Color(0xEB, 0xF2, 0xEC);

    // Typography and borders
    public static final Color TEXT_PRIMARY = new Color(0x2B, 0x29, 0x33);
    public static final Color TEXT_SECONDARY = new Color(0x69, 0x65, 0x73);
    public static final Color TEXT_MUTED = new Color(0x95, 0x90, 0x9E);
    public static final Color BORDER_SUBTLE = new Color(0xE6, 0xE0, 0xD4);
    public static final Color BORDER_STRONG = new Color(0xD7, 0xCF, 0xC1);
    public static final Color SHADOW_SOFT = new Color(0x2B, 0x29, 0x33, 12);

    // Font family resolution
    private static final String FONT_FAMILY = resolveFontFamily();

    public static final Font FONT_BRAND = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_SECTION_TITLE = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font FONT_STAT_VALUE = new Font(FONT_FAMILY, Font.BOLD, 28);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_MEDIUM = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_NAV = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font FONT_NAV_ACTIVE = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_CAPTION = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 11);

    public static final int CARD_RADIUS = 16;
    public static final int BUTTON_RADIUS = 10;

    private VibeTheme() {
        // Utility class
    }

    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Text", "SansSerif"};
        Set<String> available = new HashSet<>(
                Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
        );
        for (String candidate : preferred) {
            if (available.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }
}
