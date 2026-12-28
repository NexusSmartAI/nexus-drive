/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** All colours of the launcher, as ARGB values. Text colours have at least 4.5:1 contrast on every surface. */
public final class Palette {
    public enum Accent {
        BLUE(0xFF1559A8, 0xFF7AB8FF),
        TEAL(0xFF00605A, 0xFF5FD0C5),
        GREEN(0xFF22632B, 0xFF86D68B),
        AMBER(0xFF7A4B00, 0xFFF5BE55),
        VIOLET(0xFF6A3FA0, 0xFFC9A9FF);

        public final int day;
        public final int night;

        Accent(int day, int night) {
            this.day = day;
            this.night = night;
        }
    }

    public final boolean night;
    /** Behind everything. */
    public final int background;
    /** Widget cards. */
    public final int surface;
    /** Buttons and fields on a card. */
    public final int raised;
    public final int text;
    /** Labels and less important text. */
    public final int textDim;
    /** Thin lines. Not for text. */
    public final int line;
    public final int accent;
    /** Text and icons on top of the accent colour. */
    public final int onAccent;
    public final int good;
    public final int warning;
    public final int danger;

    private Palette(boolean night, Accent a) {
        this.night = night;
        background = night ? 0xFF0E1113 : 0xFFEDEFF0;
        surface = night ? 0xFF171B1E : 0xFFFAFBFB;
        raised = night ? 0xFF232A2E : 0xFFE1E5E7;
        text = night ? 0xFFEEF1F2 : 0xFF15191B;
        textDim = night ? 0xFFA9B3B8 : 0xFF4A555B;
        line = night ? 0xFF2F383D : 0xFFC5CCD0;
        accent = night ? a.night : a.day;
        onAccent = night ? 0xFF0E1113 : 0xFFFFFFFF;
        good = night ? 0xFF6FCF97 : 0xFF1B6B3A;
        warning = night ? 0xFFF2C14E : 0xFF7A4F00;
        danger = night ? 0xFFFF8A80 : 0xFFB3261E;
    }

    public static Palette of(boolean night, Accent accent) {
        return new Palette(night, accent);
    }

    /** The same colour with another opacity, 0 to 255. */
    public static int alpha(int color, int alpha) {
        return (color & 0xFFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    /** WCAG contrast between two opaque colours, 1 to 21. */
    public static double contrast(int a, int b) {
        double x = luminance(a);
        double y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    private static double luminance(int c) {
        return 0.2126 * channel(c >> 16) + 0.7152 * channel(c >> 8) + 0.0722 * channel(c);
    }

    private static double channel(int c) {
        double v = (c & 0xFF) / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
