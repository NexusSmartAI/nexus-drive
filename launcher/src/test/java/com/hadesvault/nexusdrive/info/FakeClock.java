/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Cancel;

import java.util.ArrayList;
import java.util.List;

/** A clock with timers that runs only when the test says so. */
final class FakeClock {
    private static final class Timer {
        final long at;
        final Runnable body;

        Timer(long at, Runnable body) {
            this.at = at;
            this.body = body;
        }
    }

    long now = 100000;
    private final List<Timer> timers = new ArrayList<>();

    Cancel later(long delay, Runnable r) {
        Timer t = new Timer(now + delay, r);
        timers.add(t);
        return () -> timers.remove(t);
    }

    int waiting() {
        return timers.size();
    }

    void pass(long ms) {
        long end = now + ms;
        while (true) {
            Timer first = null;
            for (Timer t : timers) {
                if (t.at <= end && (first == null || t.at < first.at)) first = t;
            }
            if (first == null) break;
            timers.remove(first);
            now = Math.max(now, first.at);
            first.body.run();
        }
        now = end;
    }
}
