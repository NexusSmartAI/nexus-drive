/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

/** Where the dials of the car values stand, side by side, in pixels. Free of Android types. */
final class DialRow {
    static final int MOST = 4;
    /** With less room for each there is one less. */
    private static final float LEAST_COLUMN = 100;

    final int count;
    final float column;
    final float y;
    final float radius;
    /** Pixels of one unit of the drawing. */
    final float k;

    DialRow(int wanted, float w, float h, float dp) {
        int fit = Math.max(1, (int) (w / (LEAST_COLUMN * dp)));
        count = Math.min(Math.min(MOST, wanted), fit);
        column = count == 0 ? w : w / count;
        y = h / 2;
        radius = Math.min(0.4219f * h, column / 2 - 6 * dp);
        k = h / 128;
    }

    float x(int i) {
        return column * (i + 0.5f);
    }
}
