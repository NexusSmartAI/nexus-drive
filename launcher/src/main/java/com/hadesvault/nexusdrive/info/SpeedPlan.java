/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * Where the dial of the speed and the compass stand in the card of the speed, in pixels. The dial is lying oval, so its number
 * is large in a low tile. Its light runs in a groove from the gap at the lower edge, where the unit stands, over the left end
 * and the top to the other side of the gap. The picture behind the screen and the view above it both ask here. Free of
 * Android types.
 */
final class SpeedPlan {
    /** The height of the card in the drawing. */
    private static final float HEIGHT = 128;
    private static final float HIGH = 116;
    private static final float LONG = 245;
    /** The shortest dial that still has room for three digits. */
    private static final float SHORT = 174;
    /** From the edge of the dial to the middle of the groove. */
    static final float GROOVE = 9.5f;
    /** From the edge of the dial to the field with the number. */
    static final float FACE = 16.5f;
    /** Half of the gap at the lower edge. */
    private static final float GAP = 40;
    /** What the drawing leaves free beside dial and compass, and the share of it that lies between the two. */
    private static final float FREE = 58;
    private static final float BETWEEN = 0.7f;
    /** The radius of the compass in the drawing. */
    static final float COMPASS = 54;

    /** Pixels of one unit of the dial. */
    final float k;
    /** The dial. Its ends are half circles. */
    final float left;
    final float top;
    final float width;
    final float height;
    /** Middle of the dial. */
    final float x;
    final float y;
    /** Of the groove at the two ends, and half of the straight part between them. */
    final float radius;
    final float straight;
    /** Pixels of one unit of the compass; 0 when there is no room for it. */
    final float compass;
    final float compassX;
    final float compassY;
    /** From one end of the groove to the gap. */
    private final float foot;

    SpeedPlan(float w, float h, float dp) {
        k = Math.min(h / HEIGHT, w / (SHORT + 10));
        float least = 10 * dp;
        float round = COMPASS * k;
        // First the dial gets shorter, then the compass smaller.
        float room = w - 5 * k - 2 * round - 2 * least;
        if (room < SHORT * k) round = (w - 5 * k - SHORT * k - 2 * least) / 2;
        if (round < 28 * dp) round = 0;
        compass = round / COMPASS;
        width = Math.max(SHORT * k, Math.min(LONG * k, round == 0 ? w - 10 * k : w - 5 * k - 2 * round - 2 * least));
        height = HIGH * k;
        float free = w - 5 * k - width - 2 * round;
        // In a wide tile the two stand further apart and not at its left end.
        float more = Math.max(0, free - FREE * k) / 3;
        left = round == 0 ? (w - width) / 2 : 5 * k + more;
        top = (h - height) / 2;
        x = left + width / 2;
        y = h / 2;
        compassX = left + width + (free - 2 * more) * BETWEEN + more * 0.5f + round;
        compassY = y;
        radius = height / 2 - GROOVE * k;
        straight = width / 2 - height / 2;
        foot = Math.max(0, straight - GAP * k);
    }

    /** Length of the groove. */
    float length() {
        return 2 * (foot + straight) + 2 * arc();
    }

    private float arc() {
        return (float) Math.PI * radius;
    }

    /** How far the light runs along the three parts up to this share of the scale: lower left, left end, and so on. */
    float[] parts(float share) {
        float left = length() * Math.max(0, Math.min(1, share));
        float[] lengths = {foot, arc(), 2 * straight, arc(), foot};
        for (int i = 0; i < lengths.length; i++) {
            lengths[i] = Math.min(lengths[i], left);
            left -= lengths[i];
        }
        // The ends in degrees.
        lengths[1] = (float) Math.toDegrees(lengths[1] / radius);
        lengths[3] = (float) Math.toDegrees(lengths[3] / radius);
        return lengths;
    }

    /** @return x, y and the direction to the outside at this share of the scale */
    float[] at(float share) {
        float[] p = parts(share);
        if (p[4] > 0) return new float[]{x + straight - p[4], y + radius, 0, 1};
        if (p[3] > 0) return end(x + straight, p[3] - 90);
        if (p[2] > 0) return new float[]{x - straight + p[2], y - radius, 0, -1};
        if (p[1] > 0) return end(x - straight, 90 + p[1]);
        return new float[]{x - straight + foot - p[0], y + radius, 0, 1};
    }

    private float[] end(float middle, float degrees) {
        float c = (float) Math.cos(Math.toRadians(degrees));
        float s = (float) Math.sin(Math.toRadians(degrees));
        return new float[]{middle + radius * c, y + radius * s, c, s};
    }

    /** Where the light begins. */
    float startX() {
        return x - straight + foot;
    }
}
