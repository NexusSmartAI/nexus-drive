/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.MapKeySide;

/**
 * Where the keys on the map go, in dp, for any size of the map. The navigation app is always there, at the lower end of the
 * column. Zoom stands at the upper end: one above the other, side by side when that is too high, and not at all in a very low
 * map, where two fingers still zoom. Free of Android types.
 */
final class KeyPlan {
    static final int KEY = 64;
    static final int EDGE = 10;
    static final int GAP = 8;
    /** The key for Google Maps with the name of the app. */
    static final int WIDE = 182;
    /** The column with its edges. */
    static final int COLUMN = KEY + 2 * EDGE;
    /** Around the middle of the mark for the car, and the height that the plate of a warning takes at the lower edge. */
    private static final int CAR = 20;
    private static final int PLATE = 110;
    /** It stands so much higher above the wide key. */
    private static final int HIGHER = 40;

    final boolean zoom;
    /** From the edge with the column to the key, and from the top. */
    final int plusSide;
    final int minusSide;
    final int minusTop;
    /** How much of the width the upper end of the column takes. */
    final int taken;
    /** There is room for the wide key. */
    final boolean wide;
    /** The car must not stand lower than this, or the plate of a warning would cover it. */
    final float lowest;
    private final boolean left;

    /** @param left the column is at the left edge */
    KeyPlan(int width, int height, boolean left) {
        this.left = left;
        int next = KEY + GAP;
        boolean tall = height >= 2 * EDGE + 2 * next + KEY;
        boolean beside = !tall && height >= 2 * EDGE + next + KEY && width >= 2 * EDGE + next + KEY;
        zoom = tall || beside;
        // Minus is always the left one of the two.
        plusSide = beside && left ? EDGE + next : EDGE;
        minusSide = beside && !left ? EDGE + next : EDGE;
        minusTop = tall ? EDGE + next : EDGE;
        taken = beside ? COLUMN + next : zoom ? COLUMN : 0;
        wide = MapKeySide.wideKey(width, height);
        lowest = Math.max(56, height - PLATE - CAR - (wide ? HIGHER : 0));
    }

    /** Where the car stands from the left: in the middle, or as near to it as two keys side by side allow. */
    float carX(float width) {
        if (taken <= COLUMN) return width / 2;
        float free = Math.max(taken / 2f, width - taken);
        float x = Math.min(width / 2, Math.max(free / 2, width - taken - CAR));
        return left ? width - x : x;
    }
}
