/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Softens a small opaque picture: three times the average of the neighbours is nearly the blur of an optical lens. */
final class Blur {
    private Blur() {
    }

    /** @param sigma as in SVG, in pixels of this picture */
    static void soften(int[] pixels, int w, int h, float sigma) {
        // The width of three equal averages that together have this sigma.
        int r = Math.max(1, Math.round((float) (Math.sqrt(4 * sigma * sigma + 1) - 1) / 2));
        int[] line = new int[Math.max(w, h)];
        for (int turn = 0; turn < 3; turn++) {
            for (int y = 0; y < h; y++) line(pixels, y * w, 1, w, r, line);
            for (int x = 0; x < w; x++) line(pixels, x, w, h, r, line);
        }
    }

    /** One row or column. Outside the picture its edge goes on. */
    private static void line(int[] pixels, int from, int step, int n, int r, int[] line) {
        for (int i = 0; i < n; i++) line[i] = pixels[from + i * step];
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int i = -r; i <= r; i++) {
            int c = line[Math.max(0, Math.min(n - 1, i))];
            red += c >> 16 & 0xFF;
            green += c >> 8 & 0xFF;
            blue += c & 0xFF;
        }
        int all = 2 * r + 1;
        for (int i = 0; i < n; i++) {
            pixels[from + i * step] = 0xFF000000 | (red + r) / all << 16 | (green + r) / all << 8 | (blue + r) / all;
            int out = line[Math.max(0, i - r)];
            int in = line[Math.min(n - 1, i + r + 1)];
            red += (in >> 16 & 0xFF) - (out >> 16 & 0xFF);
            green += (in >> 8 & 0xFF) - (out >> 8 & 0xFF);
            blue += (in & 0xFF) - (out & 0xFF);
        }
    }
}
