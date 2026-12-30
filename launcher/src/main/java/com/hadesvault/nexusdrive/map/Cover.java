/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** How much of a tile the map file covers. Allocates nothing after it was made. */
final class Cover {
    static final int NONE = 0;
    static final int PART = 1;
    static final int FULL = 2;

    private final double left;
    private final double top;
    private final double right;
    private final double bottom;
    private final int minZoom;

    Cover(MapHeader h) {
        this(h.minLatitude, h.minLongitude, h.maxLatitude, h.maxLongitude, h.minZoom);
    }

    /** Degrees in millionths. */
    Cover(int minLatitude, int minLongitude, int maxLatitude, int maxLongitude, int minZoom) {
        left = Mercator.x(minLongitude / 1e6);
        right = Mercator.x(maxLongitude / 1e6);
        top = Mercator.y(maxLatitude / 1e6);
        bottom = Mercator.y(minLatitude / 1e6);
        this.minZoom = minZoom;
    }

    /** Whether the file has this place, but begins only further in; see TilePlan about the one level before that. */
    boolean tooFar(double zoom, double x, double y) {
        return Math.round(zoom) < minZoom - 1
                && of(minZoom, Mercator.tile(x, minZoom), Mercator.tile(y, minZoom)) != NONE;
    }

    int of(int zoom, int x, int y) {
        if (zoom < minZoom) return NONE;
        double size = 1.0 / (1 << zoom);
        double l = x * size;
        double t = y * size;
        double r = l + size;
        double b = t + size;
        if (r <= left || l >= right || b <= top || t >= bottom) return NONE;
        return l >= left && r <= right && t >= top && b <= bottom ? FULL : PART;
    }
}
