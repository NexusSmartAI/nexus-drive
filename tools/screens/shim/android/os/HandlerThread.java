/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.os;

public class HandlerThread extends Thread {
    public HandlerThread(String name) {
        super(name);
        setDaemon(true);
    }

    public HandlerThread(String name, int priority) {
        this(name);
    }

    public Looper getLooper() {
        return Looper.getMainLooper();
    }

    public boolean quitSafely() {
        return true;
    }

    public boolean quit() {
        return true;
    }
}
