/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.os;

public final class SystemClock {
    public static long elapsedRealtime() {
        return screens.Stage.now();
    }

    public static long uptimeMillis() {
        return screens.Stage.now();
    }

    public static long elapsedRealtimeNanos() {
        return screens.Stage.now() * 1_000_000;
    }

    public static void sleep(long ms) {
    }
}
