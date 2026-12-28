/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** The rule for safe mode: three crashes within two minutes. */
final class SafeMode {
    static final int CRASHES = 3;
    static final long WINDOW_MS = 2 * 60 * 1000;

    private SafeMode() {
    }

    /**
     * @param times crash times, oldest first, on the elapsedRealtime scale: the player's wall clock often jumps.
     *              After a reboot the scale starts again, which shows as a time that goes backwards.
     */
    static boolean needed(long[] times) {
        int n = times.length;
        if (n < CRASHES) return false;
        for (int i = n - CRASHES + 1; i < n; i++) {
            if (times[i] < times[i - 1]) return false;
        }
        return times[n - 1] - times[n - CRASHES] <= WINDOW_MS;
    }
}
