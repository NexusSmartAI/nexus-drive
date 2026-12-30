/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

/** Tells a swipe to the side from a tap and from scrolling. Free of Android types. */
final class Swipe {
    /** So far a finger has to move, in dp. More than the shaking of a hand in a driving car. */
    static final int LEAST_DP = 40;
    /** So many times further to the side than up or down. */
    private static final float FLAT = 1.5f;

    private Swipe() {
    }

    /** @return -1 for a swipe to the left, 1 to the right, 0 for none so far */
    static int direction(float dx, float dy, float least) {
        if (Math.abs(dx) < least || Math.abs(dx) < FLAT * Math.abs(dy)) return 0;
        return dx < 0 ? -1 : 1;
    }
}
