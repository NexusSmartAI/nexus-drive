/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

/** When a widget that has failed starts again by itself. */
final class RestartRules {
    private static final long[] PAUSES = {10_000, 60_000, 5 * 60_000, 15 * 60_000};
    /** After running so long, earlier faults do not count any more. */
    static final long GOOD_MS = 10 * 60_000;

    private RestartRules() {
    }

    /** @return faults in a row, with the one that has just happened after running for so long */
    static int count(int before, long ranMs) {
        return ranMs >= GOOD_MS ? 1 : before + 1;
    }

    /** @return -1 when only a tap may start it again */
    static long pause(int faults) {
        return faults < 1 || faults > PAUSES.length ? -1 : PAUSES[faults - 1];
    }
}
