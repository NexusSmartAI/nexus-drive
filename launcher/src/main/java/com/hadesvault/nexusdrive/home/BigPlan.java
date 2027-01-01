/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.home.HomePlan.Box;

/**
 * The two sunken fields in the tile of the big place, in pixels from its corner: the names of the pages one above the other at
 * the side of the menu, and the page beside them. Free of Android types.
 */
final class BigPlan {
    /** From the edge of the tile to the fields, and between them, in dp. */
    static final int INSET = 8;
    /** How wide the field with the names is, in dp. */
    static final int NAMES = 64;
    /** All gaps across. */
    static final int AROUND = 3 * INSET;

    /** Null with only one page. */
    final Box names;
    final Box page;

    /** @param right the menu is at the right, and the names are always beside it */
    BigPlan(int width, int height, float density, boolean pages, boolean right) {
        int in = Math.round(INSET * density);
        int wide = pages ? Math.round(NAMES * density) : 0;
        int taken = pages ? wide + in : 0;
        int high = height - 2 * in;
        names = pages ? new Box(right ? width - in - wide : in, in, wide, high) : null;
        page = new Box(right ? in : in + taken, in, width - 2 * in - taken, high);
    }
}
