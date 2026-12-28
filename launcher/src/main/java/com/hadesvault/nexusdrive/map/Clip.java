/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.Arrays;

/**
 * Cuts an area to a rectangle, one side after the other. Without this, a hostile or very large area would
 * give the drawing code huge coordinates.
 */
final class Clip {
    private float[] from = new float[256];
    private float[] to = new float[256];

    /** The result of the last call. */
    float[] points() {
        return from;
    }

    /** @return the number of values (x and y in turns) in points(), 0 when nothing is left */
    int area(float[] ring, int start, int end, float min, float max) {
        int n = end - start;
        if (from.length < n) from = new float[n];
        System.arraycopy(ring, start, from, 0, n);
        for (int side = 0; side < 4 && n > 0; side++) n = cut(n, side & 1, side < 2 ? min : max, side < 2);
        return n;
    }

    void trim() {
        from = new float[256];
        to = new float[256];
    }

    private int cut(int n, int axis, float edge, boolean keepAbove) {
        // One side of the cut adds at most one point for each point.
        if (to.length < n * 2) to = Arrays.copyOf(to, n * 2);
        int out = 0;
        float px = from[n - 2];
        float py = from[n - 1];
        boolean pIn = inside(axis == 0 ? px : py, edge, keepAbove);
        for (int i = 0; i < n; i += 2) {
            float x = from[i];
            float y = from[i + 1];
            boolean in = inside(axis == 0 ? x : y, edge, keepAbove);
            if (in != pIn) {
                float t = axis == 0 ? (edge - px) / (x - px) : (edge - py) / (y - py);
                to[out++] = axis == 0 ? edge : px + t * (x - px);
                to[out++] = axis == 0 ? py + t * (y - py) : edge;
            }
            if (in) {
                to[out++] = x;
                to[out++] = y;
            }
            px = x;
            py = y;
            pIn = in;
        }
        float[] swap = from;
        from = to;
        to = swap;
        return out;
    }

    private static boolean inside(float v, float edge, boolean above) {
        return above ? v >= edge : v <= edge;
    }
}
