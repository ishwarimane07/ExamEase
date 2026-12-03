package com.examease.service;

/** Stable, pleasant colours for subjects (used by charts and cards). */
public final class ColorPalette {

    private static final String[] COLORS = {
            "#6366f1", // indigo
            "#8b5cf6", // violet
            "#ec4899", // pink
            "#f59e0b", // amber
            "#10b981", // emerald
            "#06b6d4", // cyan
            "#ef4444", // red
            "#14b8a6", // teal
            "#a855f7", // purple
            "#f97316", // orange
            "#3b82f6", // blue
            "#84cc16"  // lime
    };

    private ColorPalette() {
    }

    public static String forId(Long id) {
        if (id == null) return COLORS[0];
        return COLORS[Math.floorMod(id.intValue(), COLORS.length)];
    }
}
