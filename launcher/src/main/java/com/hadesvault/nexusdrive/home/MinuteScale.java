/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

/** The fine scale below the clock: 60 marks, one for each minute of the hour. Free of Android types. */
final class MinuteScale {
    static final int MARKS = 60;

    private MinuteScale() {
    }

    /**
     * Fills x1, y1, x2, y2 for every mark. Marks stand on the bottom line; every fifth one is taller.
     *
     * @param out at least MARKS * 4 long
     */
    static void lines(float[] out, float width, float bottom, float small, float tall, float stroke) {
        float room = Math.max(0, width - stroke);
        for (int i = 0; i < MARKS; i++) {
            float x = stroke / 2 + room * i / (MARKS - 1);
            out[i * 4] = x;
            out[i * 4 + 1] = bottom;
            out[i * 4 + 2] = x;
            out[i * 4 + 3] = bottom - (i % 5 == 0 ? tall : small);
        }
    }

    /** How many marks are lit at this minute, 1 to 60. */
    static int lit(int minute) {
        return Math.max(0, Math.min(MARKS - 1, minute)) + 1;
    }
}
