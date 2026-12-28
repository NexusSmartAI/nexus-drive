/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** Web Mercator. The whole world is the square 0..1, with x to the east and y to the south. */
final class Mercator {
    static final double MAX_LATITUDE = 85.05112877980659;
    private static final double EQUATOR_M = 40075016.686;

    private Mercator() {
    }

    static double x(double longitude) {
        return (longitude + 180) / 360;
    }

    static double y(double latitude) {
        double lat = Math.max(-MAX_LATITUDE, Math.min(MAX_LATITUDE, latitude));
        double s = Math.sin(Math.toRadians(lat));
        return 0.5 - Math.log((1 + s) / (1 - s)) / (4 * Math.PI);
    }

    static double longitude(double x) {
        return x * 360 - 180;
    }

    static double latitude(double y) {
        return Math.toDegrees(Math.atan(Math.sinh(Math.PI * (1 - 2 * y))));
    }

    /** Column or row of the tile that holds a position 0..1. */
    static int tile(double unit, int zoom) {
        int count = 1 << zoom;
        return (int) Math.max(0, Math.min(count - 1, Math.floor(unit * count)));
    }

    /** How much of the world square one metre covers at this y. */
    static double unitsPerMetre(double y) {
        return Math.cosh(Math.PI * (1 - 2 * y)) / EQUATOR_M;
    }
}
