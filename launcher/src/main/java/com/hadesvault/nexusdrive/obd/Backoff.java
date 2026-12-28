/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

/** Growing pauses between attempts. */
final class Backoff {
    private final long[] steps;
    private int at;

    Backoff(long... steps) {
        this.steps = steps.clone();
    }

    /** To reach the adapter. */
    static Backoff adapter() {
        return new Backoff(2000, 5000, 10_000, 20_000, 40_000, 60_000);
    }

    /** To hear from the car while the adapter answers. The question itself may take many seconds. */
    static Backoff car() {
        return new Backoff(3000, 5000, 10_000, 20_000, 30_000);
    }

    long next() {
        long pause = steps[at];
        if (at < steps.length - 1) at++;
        return pause;
    }

    void reset() {
        at = 0;
    }
}
