/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.os;

public final class Looper {
    private static final Looper MAIN = new Looper();

    public static Looper getMainLooper() {
        return MAIN;
    }

    public static Looper myLooper() {
        return MAIN;
    }

    public boolean isCurrentThread() {
        return Thread.currentThread() == screens.Stage.MAIN;
    }

    public Thread getThread() {
        return screens.Stage.MAIN;
    }
}
