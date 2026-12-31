/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class LightingColorFilter extends ColorFilter {
    private final int times;
    private final int plus;

    public LightingColorFilter(int times, int plus) {
        this.times = times;
        this.plus = plus;
    }

    @Override
    int of(int c) {
        int out = c & 0xFF000000;
        for (int s = 16; s >= 0; s -= 8) out |= Math.min(255, (c >> s & 255) * (times >> s & 255) / 255 + (plus >> s & 255)) << s;
        return out;
    }
}
