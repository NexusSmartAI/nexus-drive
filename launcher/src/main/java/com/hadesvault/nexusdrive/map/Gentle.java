/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.function.BooleanSupplier;

/**
 * Makes a long transfer give way. A short rest after each block limits the speed. When a rest takes much longer than it
 * should, the processor has more important work, and the next rests are long. While the car drives backwards nothing is
 * loaded at all. Used by the thread of the transfer only.
 */
final class Gentle {
    /** Time, as an interface so that tests do not have to wait. */
    interface Clock {
        long now();

        void sleep(long ms) throws InterruptedException;
    }

    static final Clock REAL = new Clock() {
        @Override
        public long now() {
            return System.nanoTime() / 1_000_000L;
        }

        @Override
        public void sleep(long ms) throws InterruptedException {
            Thread.sleep(ms);
        }
    };

    /** With blocks of 32 KB at most about 4 MB each second, more than most phones give. */
    private static final long REST_MS = 8;
    private static final long LONG_REST_MS = 200;
    private static final long LATE_MS = 25;
    private static final long LOOK_MS = 500;
    /** After that the server would hang up anyway. The transfer goes on later where it stopped. */
    private static final long MOST_HOLD_MS = 40_000;

    private final Clock clock;
    private final BooleanSupplier hold;
    private double late;
    private long lookedAt = Long.MIN_VALUE;

    Gentle(Clock clock, BooleanSupplier hold) {
        this.clock = clock;
        this.hold = hold;
    }

    /** After each block. */
    void block() throws IOException {
        try {
            long began = clock.now();
            boolean busy = late > LATE_MS;
            long rest = busy ? LONG_REST_MS : REST_MS;
            clock.sleep(rest);
            long now = clock.now();
            late = late * 0.9 + Math.max(0, now - began - rest) * 0.1;
            if (lookedAt != Long.MIN_VALUE && now - lookedAt < LOOK_MS) return;
            lookedAt = now;
            while (hold.getAsBoolean()) {
                if (clock.now() - now >= MOST_HOLD_MS) throw new IOException("held");
                clock.sleep(LOOK_MS);
            }
            lookedAt = clock.now();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException();
        }
    }
}
