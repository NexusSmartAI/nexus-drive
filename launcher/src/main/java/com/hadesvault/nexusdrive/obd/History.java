/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Arrays;

/** The last readings of one value, for the graph. Fixed size. */
final class History {
    static final int SIZE = 600;
    /** Length of the graph. */
    static final long SPAN_MS = 120_000;
    /** Between readings further apart than this no line is drawn. */
    static final long GAP_MS = 8000;

    private final long[] times = new long[SIZE];
    private final float[] values = new float[SIZE];
    private int start;
    private int count;

    void add(long time, double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return;
        int at = (start + count) % SIZE;
        times[at] = time;
        values[at] = (float) value;
        if (count < SIZE) count++;
        else start = (start + 1) % SIZE;
    }

    void clear() {
        count = 0;
    }

    /** Copies the readings since the given time, oldest first. The arrays need SIZE places. Returns the count. */
    int copy(long since, long[] timesTo, float[] valuesTo) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            int at = (start + i) % SIZE;
            if (times[at] < since) continue;
            timesTo[n] = times[at];
            valuesTo[n++] = values[at];
        }
        Arrays.fill(valuesTo, n, SIZE, 0);
        return n;
    }
}
