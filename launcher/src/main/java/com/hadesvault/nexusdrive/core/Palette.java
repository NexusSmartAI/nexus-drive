/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * All colours of the launcher, as ARGB values: one look, dark and light. Text colours have at least 4.5:1 contrast on every
 * surface. Amber and red are only for real warnings and faults.
 */
public final class Palette {
    public final boolean night;
    /** Behind everything. Also the ground of Radar in the dark look. */
    public final int background;
    /** The sky of the home screen, from its top down to the line. */
    public final int skyTop;
    public final int skyLow;
    /** Tiles. */
    public final int surface;
    /** Keys and fields. */
    public final int raised;
    /** Behind the chosen answer and the main tile. Always with a frame, a bar or a tick as well. */
    public final int chosen;
    /** Thin lines, and the frame of an answer that is not chosen. Not for text. */
    public final int line;
    /** Shapes that must be seen, such as the corners of the 360 place. Not for text. */
    public final int edge;
    public final int text;
    /** Labels and less important text. */
    public final int textDim;
    /** What can be touched or is chosen. */
    public final int accent;
    /** Text and icons on top of the accent colour. */
    public final int onAccent;
    /** The part of the line that is lit by the speed. */
    public final int speedLight;
    /** The own car, the steering wheel and drawings in the settings. */
    public final int own;
    public final int ownGlass;
    public final int cloud;
    /** Sun and moon. Never amber: that is a warning. */
    public final int sun;
    /** Only for finished jobs in the settings. Never near Radar: nothing there may look like a promise. */
    public final int good;
    /** Text and icons of a warning. */
    public final int warning;
    public final int danger;
    /** The line of a warning. Not for text. */
    public final int warnLine;
    public final int dangerLine;
    /** The plate behind the words of a warning, and the words on it. */
    public final int warnPlate;
    public final int onWarnPlate;
    public final int dangerPlate;
    public final int onDangerPlate;

    private Palette(boolean night) {
        this.night = night;
        background = night ? 0xFF0B0815 : 0xFFEAE6F2;
        skyTop = night ? 0xFF0B0815 : 0xFFF7F5FB;
        skyLow = night ? 0xFF211848 : 0xFFD9D0EE;
        surface = night ? 0xFF151024 : 0xFFFAF8FD;
        raised = night ? 0xFF221A3A : 0xFFE3DCF0;
        chosen = night ? 0xFF2C2150 : 0xFFD6CAEE;
        line = night ? 0xFF3B3158 : 0xFFBDB2D3;
        edge = night ? 0xFF75688F : 0xFF81759F;
        text = night ? 0xFFF4F0FB : 0xFF1A1329;
        textDim = night ? 0xFFB4A9CF : 0xFF51476A;
        accent = night ? 0xFFBFA4FF : 0xFF5B33B8;
        onAccent = night ? 0xFF160D2C : 0xFFFFFFFF;
        speedLight = night ? 0xFFD9C9FF : 0xFF5B33B8;
        own = night ? 0xFFF6EAD8 : 0xFF5B33B8;
        ownGlass = night ? 0xFF2B2036 : 0xFFE3DCF0;
        cloud = night ? 0xFF98A0CC : 0xFF7F88B8;
        sun = night ? 0xFFF6EAD8 : 0xFF8E78C8;
        good = night ? 0xFF7BD3A0 : 0xFF155A30;
        warning = night ? 0xFFFFB938 : 0xFF7A4400;
        danger = night ? 0xFFFF7A70 : 0xFFA31F18;
        warnLine = night ? 0xFFFFB938 : 0xFFB85C00;
        dangerLine = night ? 0xFFFF5A4D : 0xFFB3261E;
        warnPlate = 0xFFFFB938;
        onWarnPlate = 0xFF1D1200;
        dangerPlate = night ? 0xFFFF6B5E : 0xFFB3261E;
        onDangerPlate = night ? 0xFF240300 : 0xFFFFFFFF;
    }

    public static Palette of(boolean night) {
        return new Palette(night);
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
