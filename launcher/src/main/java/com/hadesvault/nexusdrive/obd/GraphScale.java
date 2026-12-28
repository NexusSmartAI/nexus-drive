/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

/** Lower and upper end of the graph for a set of readings. */
final class GraphScale {
    float low;
    float high;

    /**
     * Leaves a little room above and below, and never shows less than leastSpan, so that noise stays small.
     *
     * @return false when there is nothing to show
     */
    boolean fit(float[] values, int count, double leastSpan) {
        if (count == 0) return false;
        low = Float.MAX_VALUE;
        high = -Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            low = Math.min(low, values[i]);
            high = Math.max(high, values[i]);
        }
        float span = (float) Math.max(leastSpan, (high - low) * 1.1);
        boolean neverNegative = low >= 0;
        float middle = (low + high) / 2;
        low = middle - span / 2;
        high = middle + span / 2;
        if (neverNegative && low < 0) {
            high -= low;
            low = 0;
        }
        return true;
    }

    /** 0 at the lower end, 1 at the upper. */
    float place(float value) {
        return (value - low) / (high - low);
    }
}
