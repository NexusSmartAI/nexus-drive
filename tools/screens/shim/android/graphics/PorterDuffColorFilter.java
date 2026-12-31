/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class PorterDuffColorFilter extends ColorFilter {
    private final int color;
    private final PorterDuff.Mode mode;

    public PorterDuffColorFilter(int color, PorterDuff.Mode mode) {
        this.color = color;
        this.mode = mode;
    }

    @Override
    int of(int c) {
        if (mode == PorterDuff.Mode.MULTIPLY) return ColorMatrixColorFilter.multiply(c, color);
        if (mode == PorterDuff.Mode.SRC_ATOP) {
            int a = color >>> 24;
            int out = c & 0xFF000000;
            for (int s = 16; s >= 0; s -= 8) out |= ((color >> s & 255) * a + (c >> s & 255) * (255 - a)) / 255 << s;
            return out;
        }
        return color & 0xFFFFFF | (c >>> 24) * (color >>> 24) / 255 << 24;
    }
}
