/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Fix;

/**
 * Where the car drives to, in steps of 45 degrees. A car that stands keeps its direction. After a pause without positions it
 * may have turned, so nothing is known until it drives again. Free of Android types.
 */
final class Heading {
    static final int UNKNOWN = -1;
    private static final long PAUSE_MS = 10_000;
    /** In metres; a worse position says little about the way. */
    private static final float MOST_ERROR = 60;
    /** So far beyond the edge of its step the arrow stays, so that it does not go to and fro. In degrees. */
    private static final float STAYS = 5;

    private int step = UNKNOWN;
    private long heard;

    void add(Fix f) {
        if (f.elapsedMs - heard > PAUSE_MS) step = UNKNOWN;
        heard = f.elapsedMs;
        if (!(f.speed > 0) || Float.isNaN(f.bearing) || f.accuracy > MOST_ERROR) return;
        if (step != UNKNOWN && Math.abs(Math.IEEEremainder(f.bearing - step * 45, 360)) <= 22.5 + STAYS) return;
        step = Math.floorMod(Math.round(f.bearing / 45), 8);
    }

    /** 0 to 7 for north, north-east, east and so on, or UNKNOWN. */
    int step() {
        return step;
    }
}
