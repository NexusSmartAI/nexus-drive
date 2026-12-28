/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.io.IOException;
import java.util.function.LongSupplier;

/** Ends a transfer that takes too long as a whole, although each single read is quick enough. One thread only. */
final class Pace {
    private final LongSupplier millis;
    private final long windowMs;
    private final long leastBytes;
    private final boolean once;
    private long windowEnd;
    private long bytesBefore;

    private Pace(LongSupplier millis, long windowMs, long leastBytes, boolean once) {
        this.millis = millis;
        this.windowMs = windowMs;
        this.leastBytes = leastBytes;
        this.once = once;
        windowEnd = millis.getAsLong() + windowMs;
    }

    /** Everything must be done within this time. */
    static Pace total(LongSupplier millis, long limitMs) {
        return new Pace(millis, limitMs, 0, true);
    }

    /** In each window of time at least so many bytes must come. */
    static Pace atLeast(LongSupplier millis, long bytes, long windowMs) {
        return new Pace(millis, windowMs, bytes, false);
    }

    /** @param bytes all bytes so far */
    void check(long bytes) throws IOException {
        long now = millis.getAsLong();
        if (now < windowEnd) return;
        if (once || bytes - bytesBefore < leastBytes) throw new IOException("too slow");
        bytesBefore = bytes;
        windowEnd = now + windowMs;
    }
}
