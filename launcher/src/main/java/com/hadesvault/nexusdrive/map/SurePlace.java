/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** Tells when the position can be trusted for choosing a country: accurate, and steady for a while without a jump. */
final class SurePlace {
    static final int LEAST_FIXES = 8;
    static final long LEAST_MS = 10_000;
    private static final float MOST_ERROR = 50;
    /** Metres per second between two positions; nothing on a road is faster. */
    private static final double JUMP = 90;
    private static final long GAP_MS = 15_000;

    private int count;
    private long firstMs;
    private long lastMs;
    private double lat;
    private double lon;

    void reset() {
        count = 0;
    }

    /**
     * @param accuracy metres, may be NaN
     * @return whether the place is sure now
     */
    boolean add(double latitude, double longitude, float accuracy, long ms) {
        if (!(accuracy <= MOST_ERROR)) return false;
        if (count > 0) {
            long step = ms - lastMs;
            if (step <= 0) return sure();
            double far = metres(lat, lon, latitude, longitude);
            if (step > GAP_MS || far > JUMP * step / 1000.0 + 2 * MOST_ERROR) count = 0;
        }
        if (count == 0) firstMs = ms;
        count++;
        lat = latitude;
        lon = longitude;
        lastMs = ms;
        return sure();
    }

    private boolean sure() {
        return count >= LEAST_FIXES && lastMs - firstMs >= LEAST_MS;
    }

    double latitude() {
        return lat;
    }

    double longitude() {
        return lon;
    }

    private static double metres(double a, double b, double c, double d) {
        double y = (c - a) * 111_200;
        double x = (d - b) * 111_200 * Math.cos(Math.toRadians(a));
        return Math.sqrt(x * x + y * y);
    }
}
