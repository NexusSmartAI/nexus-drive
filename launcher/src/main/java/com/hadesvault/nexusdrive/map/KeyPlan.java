/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/**
 * Where the keys on the map go, in dp, for any size of the map. The navigation app is always there, at the lower end of the
 * column. Zoom stands at the upper end: one above the other, side by side when that is too high, and not at all in a very low
 * map, where two fingers still zoom. Free of Android types.
 */
final class KeyPlan {
    static final int KEY = 64;
    static final int EDGE = 10;
    static final int GAP = 8;
    /** The column with its edges. */
    static final int COLUMN = KEY + 2 * EDGE;

    final boolean zoom;
    /** From the edge with the column to the key, and from the top. */
    final int plusSide;
    final int minusSide;
    final int minusTop;
    /** How much of the width the upper end of the column takes. */
    final int taken;

    /** @param left the column is at the left edge */
    KeyPlan(int width, int height, boolean left) {
        int next = KEY + GAP;
        boolean tall = height >= 2 * EDGE + 2 * next + KEY;
        boolean beside = !tall && height >= 2 * EDGE + next + KEY && width >= 2 * EDGE + next + KEY;
        zoom = tall || beside;
        // Minus is always the left one of the two.
        plusSide = beside && left ? EDGE + next : EDGE;
        minusSide = beside && !left ? EDGE + next : EDGE;
        minusTop = tall ? EDGE + next : EDGE;
        taken = beside ? COLUMN + next : zoom ? COLUMN : 0;
    }
}
