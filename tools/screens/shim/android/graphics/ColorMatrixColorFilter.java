/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class ColorMatrixColorFilter extends ColorFilter {
    private final float[] m;

    public ColorMatrixColorFilter(float[] m) {
        this.m = m.clone();
    }

    public ColorMatrixColorFilter(ColorMatrix m) {
        this(m.getArray());
    }

    @Override
    int of(int c) {
        float[] in = {c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24, 1};
        int[] out = new int[4];
        for (int i = 0; i < 4; i++) {
            float v = 0;
            for (int k = 0; k < 5; k++) v += m[i * 5 + k] * in[k];
            out[i] = Math.max(0, Math.min(255, Math.round(v)));
        }
        return out[3] << 24 | out[0] << 16 | out[1] << 8 | out[2];
    }

    static int multiply(int a, int b) {
        int out = 0;
        for (int s = 24; s >= 0; s -= 8) out |= (a >>> s & 255) * (b >>> s & 255) / 255 << s;
        return out;
    }
}
