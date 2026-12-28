/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * Tries something again by itself, with growing pauses; the last pause repeats. At most one try waits at a time.
 * Use it only while visible: cancel() belongs into hide(). Main thread only.
 */
public final class Retry {
    /** Exec::later, or a clock of a test. */
    public interface Later {
        Cancel later(long delayMs, Runnable r);
    }

    private final Later timer;
    private final long[] pauses;
    private int at;
    private Cancel waiting = Cancel.NONE;

    public Retry(Later timer, long... pauses) {
        this.timer = timer;
        this.pauses = pauses.clone();
    }

    /** Runs it after the next pause. A try that is still waiting is replaced. */
    public void soon(Runnable r) {
        waiting.cancel();
        waiting = timer.later(pauses[at], r);
        if (at < pauses.length - 1) at++;
    }

    /** Nothing waits any more. The pauses do not get short again. */
    public void cancel() {
        waiting.cancel();
        waiting = Cancel.NONE;
    }

    /** It works, or the user came back: start with the shortest pause next time. */
    public void reset() {
        cancel();
        at = 0;
    }
}
