/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Cancel;

import java.util.ArrayDeque;
import java.util.function.Consumer;

/**
 * Lets only a few pieces of work use the shared threads at once and keeps the others here, so that none is refused
 * and forgotten and other work gets its turn in between. Free of Android types. Main thread only.
 */
final class LoadQueue {
    /** When the shared threads have no room at all. */
    static final long PAUSE_MS = 300;

    interface Work {
        /**
         * Starts it. The answer comes later on the main thread, once, and not after cancelling: true when the work
         * has ended in any way, false when it could not start and shall come again.
         */
        Cancel start(Consumer<Boolean> answer);
    }

    interface Timer {
        Cancel later(long delayMs, Runnable r);
    }

    private final class Entry implements Cancel {
        final Work work;
        Cancel started;

        Entry(Work work) {
            this.work = work;
        }

        @Override
        public void cancel() {
            if (started == null) {
                waiting.remove(this);
                return;
            }
            if (!running.remove(this)) return;
            started.cancel();
            next();
        }
    }

    private final int atOnce;
    private final Timer timer;
    private final ArrayDeque<Entry> waiting = new ArrayDeque<>();
    private final ArrayDeque<Entry> running = new ArrayDeque<>();
    private boolean pausing;

    LoadQueue(int atOnce, Timer timer) {
        this.atOnce = atOnce;
        this.timer = timer;
    }

    Cancel add(Work work) {
        Entry e = new Entry(work);
        waiting.add(e);
        next();
        return e;
    }

    private void next() {
        while (!pausing && running.size() < atOnce && !waiting.isEmpty()) {
            Entry e = waiting.poll();
            running.add(e);
            e.started = e.work.start(ended -> answer(e, ended));
        }
    }

    private void answer(Entry e, boolean ended) {
        if (!running.remove(e)) return;
        if (!ended) {
            e.started = null;
            waiting.addFirst(e);
            if (!pausing) {
                pausing = true;
                timer.later(PAUSE_MS, () -> {
                    pausing = false;
                    next();
                });
            }
        }
        next();
    }
}
