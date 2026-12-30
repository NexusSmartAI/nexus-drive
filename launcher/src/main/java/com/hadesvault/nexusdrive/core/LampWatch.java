/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * Whether one signal of the player really tells about the headlamps, and what it tells. "1" is taken for on and "0" for off;
 * every other word is not understood. A signal that never changes says nothing, so it counts only after it has changed there
 * and back. A change counts when it has lasted for {@link #STEADY_MS}, so a flash of the headlamps changes nothing.
 * No Android classes.
 */
final class LampWatch {
    static final long STEADY_MS = 5000;
    static final int CHANGES = 2;

    enum State { UNKNOWN, OFF, ON }

    private int changes;
    private State steady = State.UNKNOWN;
    private State next = State.UNKNOWN;
    private long since;
    private boolean waiting;
    /** Until the first value of this start is sure. */
    private boolean starting = true;

    /** @param kept what {@link #toString()} gave the last time, or "" */
    LampWatch(String kept) {
        if (!kept.matches("[0-2] (unknown|off|on)")) return;
        changes = kept.charAt(0) - '0';
        steady = State.valueOf(kept.substring(2).toUpperCase(java.util.Locale.ROOT));
    }

    /**
     * After each change, and again after the returned time.
     *
     * @param value null when there is none
     * @return milliseconds until the value counts, 0 when nothing is open
     */
    long see(String value, long now) {
        State word = word(value);
        // At the start also the same value must last: it may be the last one before the engine was off.
        if (word == steady && !starting) {
            waiting = false;
            return 0;
        }
        if (!waiting || word != next) {
            waiting = true;
            next = word;
            since = now;
        }
        long left = STEADY_MS - (now - since);
        if (left > 0) return left;
        if (word != steady && word != State.UNKNOWN && steady != State.UNKNOWN) changes = Math.min(CHANGES, changes + 1);
        steady = word;
        waiting = false;
        starting = false;
        return 0;
    }

    /** UNKNOWN until the signal has proven itself. */
    State now() {
        if (changes < CHANGES || steady == State.UNKNOWN) return State.UNKNOWN;
        // The value of the last drive may be old, and a bright screen at night is worse than a dark one by day.
        return starting ? State.ON : steady;
    }

    private static State word(String value) {
        if (value == null) return State.UNKNOWN;
        String v = value.trim();
        return v.equals("1") ? State.ON : v.equals("0") ? State.OFF : State.UNKNOWN;
    }

    @Override
    public String toString() {
        return changes + " " + steady.name().toLowerCase(java.util.Locale.ROOT);
    }
}
