/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

/** Where the parts of the trip stand in the card, in pixels. The picture behind the screen and the view both ask here. Free of Android types. */
final class TripPlan {
    /** With less room for the distance the average goes. */
    private static final float LEAST_MIDDLE = 150;
    private static final float WIDEST_BAR = 420;

    /** Pixels of one unit of the drawing. */
    final float k;
    final float y;
    final float radius;
    /** Time. */
    final float left;
    /** Average speed; NaN when there is no room for it. */
    final float right;
    /** The lines beside the distance; the right one may be NaN too. */
    final float leftLine;
    final float rightLine;
    /** Middle of the distance and its bar. */
    final float middle;
    final float barLeft;
    final float barWidth;

    TripPlan(float w, float h, float dp) {
        k = h / 147;
        y = h / 2;
        radius = 0.395f * h;
        left = radius + 16 * k;
        leftLine = 2 * left + 4 * k;
        boolean both = w - 2 * leftLine >= LEAST_MIDDLE * dp;
        right = both ? w - left : Float.NaN;
        rightLine = both ? w - leftLine : Float.NaN;
        float end = both ? rightLine : w;
        middle = (leftLine + end) / 2;
        barWidth = Math.min(end - leftLine - 40 * k, WIDEST_BAR * k);
        barLeft = middle - barWidth / 2;
    }
}
