/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * Where the ring of the speed and the compass stand in the card of the speed, in pixels. The picture behind the screen and
 * the view above it both ask here. Free of Android types.
 */
final class RingPlan {
    /** The height of the card in the drawing. */
    private static final float HEIGHT = 201;
    /** The radius of the compass in the drawing. */
    static final float COMPASS = 58;

    /** Pixels of one unit of the ring. */
    final float k;
    final float x;
    final float y;
    /** Pixels of one unit of the compass; 0 when there is no room for it. */
    final float compass;
    final float compassX;
    final float compassY;

    /**
     * @param middle of the tile, seen from the upper end of the card: the ring is higher than the tile, the compass is not
     * @param tile   height of the tile
     */
    RingPlan(float w, float h, float dp, float middle, float tile) {
        k = Math.min(h, w) / HEIGHT;
        x = 100 * k;
        y = 101 * k;
        float room = w - h;
        float radius = Math.min(0.395f * tile, (room - 12 * dp) / 2);
        compass = radius < 28 * dp ? 0 : radius / COMPASS;
        compassX = h + room / 2 + Math.min(4.5f * k, Math.max(0, room / 2 - radius - 4 * dp));
        compassY = middle;
    }
}
