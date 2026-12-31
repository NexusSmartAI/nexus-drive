/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.core.Units;

/**
 * Adds up the present trip from the positions: how long, how far, how fast on average. While another app hides the home
 * screen no positions come; the straight line over such a gap is added, which is never too much, and gaps() says so.
 * A trip ends when the car has not moved for half an hour, or with the engine. Free of Android; one thread.
 */
final class TripMeter {
    static final long END_MS = 30 * 60_000;
    /** Up to this pause the speed counts as measured all the time. */
    private static final long CLOSE_MS = 5000;
    /** Metres per second over a gap; more is a fault of the receiver. */
    private static final double MOST_SPEED = 70;
    private static final float MOST_ERROR = 60;

    private long startMs = -1;
    private long movedMs = -1;
    private double metres;
    private double measuredMetres;
    private long measuredMs;
    private boolean gaps;
    private boolean known;
    private double lat;
    private double lon;
    private long lastMs;
    private double heading = Double.NaN;

    /** @param speed metres per second, 0 when standing; speed, bearing and error may be NaN */
    void add(double latitude, double longitude, float speed, float bearing, float error, long ms) {
        if (!(error <= MOST_ERROR) || known && ms <= lastMs) return;
        if (movedMs >= 0 && ms - movedMs > END_MS) clear();
        boolean moving = speed > 0;
        long step = ms - lastMs;
        if (known && step <= CLOSE_MS) {
            if (moving) {
                double way = speed * step / 1000.0;
                metres += way;
                measuredMetres += way;
                measuredMs += step;
            }
        } else if (known) {
            double line = metres(lat, lon, latitude, longitude);
            // The place of a standing car wanders; that is no way.
            if (line > 2 * MOST_ERROR && line <= MOST_SPEED * step / 1000.0) {
                metres += line;
                gaps = true;
                movedMs = ms;
            }
        }
        if (moving) {
            if (startMs < 0) startMs = ms;
            movedMs = ms;
        }
        if (!Float.isNaN(bearing)) heading = bearing;
        known = true;
        lat = latitude;
        lon = longitude;
        lastMs = ms;
    }

    private void clear() {
        startMs = -1;
        movedMs = -1;
        metres = 0;
        measuredMetres = 0;
        measuredMs = 0;
        gaps = false;
        known = false;
        heading = Double.NaN;
    }

    /** Minutes since the car has begun to move; 0 before. */
    long minutes(long now) {
        return startMs < 0 ? 0 : Math.max(0, now - startMs) / 60_000;
    }

    double metres() {
        return metres;
    }

    /** False until GPS has told the first place: then nobody knows whether the car has moved. */
    boolean known() {
        return known;
    }

    /** The distance has parts that are only straight lines, so the real way is longer. */
    boolean gaps() {
        return gaps;
    }

    /** While moving, in metres per second; NaN until there is enough for it. */
    double average() {
        return measuredMs < 60_000 ? Double.NaN : measuredMetres * 1000 / measuredMs;
    }

    /** 0 to 7 for north, north-east, east and so on, or -1 when the car has not moved yet. */
    int direction() {
        return Double.isNaN(heading) ? -1 : (int) Math.round(heading / 45) % 8;
    }

    /** @param minutes less than 0 for unknown */
    static String time(long minutes) {
        return minutes < 0 ? Units.DASH : minutes / 60 + ":" + (minutes % 60 < 10 ? "0" : "") + minutes % 60;
    }

    private static double metres(double a, double b, double c, double d) {
        double y = (c - a) * 111_200;
        double x = (d - b) * 111_200 * Math.cos(Math.toRadians((a + c) / 2));
        return Math.sqrt(x * x + y * y);
    }
}
