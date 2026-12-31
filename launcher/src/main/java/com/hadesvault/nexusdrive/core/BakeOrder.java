/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * Which part of the picture behind a screen has to be drawn again. Orders that were not carried out must not get lost: their
 * parts are added up, and after a failure everything is drawn again. Free of Android types; main thread only.
 */
final class BakeOrder {
    /** The part that the waiting order draws, unless whole(). */
    int left;
    int top;
    int right;
    int bottom;
    private boolean whole;
    private int number;
    private boolean waiting;
    /** The last order failed, so nobody knows what the picture lacks. */
    private boolean due;
    private boolean triedAgain;

    /** All of it. @return the number of this order; only the answer to the newest one counts */
    int all() {
        whole = true;
        waiting = true;
        return ++number;
    }

    /** Only one part, if possible. @param kept there is a picture of this size and theme that the part can be drawn into */
    int part(boolean kept, int l, int t, int r, int b) {
        if (!kept || due || waiting && whole) return all();
        left = waiting ? Math.min(left, l) : l;
        top = waiting ? Math.min(top, t) : t;
        right = waiting ? Math.max(right, r) : r;
        bottom = waiting ? Math.max(bottom, b) : b;
        whole = false;
        waiting = true;
        return ++number;
    }

    boolean whole() {
        return whole;
    }

    boolean isNewest(int order) {
        return order == number;
    }

    void done() {
        waiting = false;
        due = false;
        triedAgain = false;
    }

    /** @return whether to try once more by itself. After that the next change does it. */
    boolean failed() {
        waiting = false;
        due = true;
        boolean again = !triedAgain;
        triedAgain = true;
        return again;
    }

    /** Nobody wants the picture any more. */
    void drop() {
        waiting = false;
        number++;
    }
}
