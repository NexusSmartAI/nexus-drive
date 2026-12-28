/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Fix;

/**
 * Turns raw positions into fixes with a clean speed: the noise of a standing car reads 0, and a speed that the
 * receiver does not give is worked out from the distance. Impossible values become unknown, never a guess.
 */
final class SpeedFilter {
    /** 432 km/h. Anything above is a fault of the receiver. */
    static final float MAX_SPEED = 120f;
    /** Two limits, so that the number does not flicker between 0 and 2 when the car creeps. */
    private static final float START = 0.8f;
    private static final float STOP = 0.4f;
    /** Positions wander more than the measured speed does, so a derived speed needs wider limits. */
    private static final float START_DERIVED = 2.0f;
    private static final float STOP_DERIVED = 1.0f;
    private static final float MAX_ERROR_DERIVED = 30f;
    private static final long MIN_STEP_MS = 500;
    private static final long MAX_STEP_MS = 5000;
    /** Below this speed the direction of a GPS receiver is random. */
    private static final float MIN_BEARING_SPEED = 1.0f;

    private boolean moving;
    private boolean anchored;
    private double anchorLat;
    private double anchorLon;
    private long anchorMs;
    private float derived = Float.NaN;
    private float derivedBearing = Float.NaN;
    private long lastMs = Long.MIN_VALUE;

    void reset() {
        moving = false;
        anchored = false;
        derived = Float.NaN;
        derivedBearing = Float.NaN;
        lastMs = Long.MIN_VALUE;
    }

    /**
     * @param speed    metres per second, or NaN when the receiver gives none
     * @param bearing  degrees, or NaN
     * @param accuracy metres, or NaN
     * @return the clean fix, or null when the position is not usable or not newer than the last one
     */
    Fix accept(double lat, double lon, float speed, float bearing, float accuracy, long elapsedMs) {
        if (!(Math.abs(lat) <= 90) || !(Math.abs(lon) <= 180)) return null;
        // Some receivers give exactly 0,0 before they have a position.
        if (lat == 0 && lon == 0) return null;
        if (elapsedMs <= lastMs) return null;
        lastMs = elapsedMs;

        boolean own = speed >= 0 && speed <= MAX_SPEED;
        float error = accuracy >= 0 && accuracy < Float.MAX_VALUE ? accuracy : Float.NaN;
        derive(lat, lon, error, elapsedMs);
        float v = own ? speed : derived;
        if (Float.isNaN(v)) {
            moving = false;
        } else {
            moving = v >= (moving ? (own ? STOP : STOP_DERIVED) : (own ? START : START_DERIVED));
            if (!moving) v = 0;
        }

        float course = Float.NaN;
        if (moving && v >= MIN_BEARING_SPEED) {
            course = bearing >= 0 && bearing <= 360 ? bearing % 360 : own ? Float.NaN : derivedBearing;
        }
        return new Fix(lat, lon, v, course, error, elapsedMs);
    }

    /** Keeps the speed between two positions that are at least half a second apart. */
    private void derive(double lat, double lon, float error, long ms) {
        long step = ms - anchorMs;
        if (anchored && step < MIN_STEP_MS) return;
        if (!anchored || step > MAX_STEP_MS || !(error <= MAX_ERROR_DERIVED)) {
            derived = Float.NaN;
            derivedBearing = Float.NaN;
        } else {
            double metres = distance(anchorLat, anchorLon, lat, lon);
            double v = metres * 1000 / step;
            derived = v <= MAX_SPEED ? (float) v : Float.NaN;
            derivedBearing = metres < 1 ? Float.NaN : (float) bearing(anchorLat, anchorLon, lat, lon);
        }
        // A bad position must not become the start of the next measurement.
        anchored = error <= MAX_ERROR_DERIVED;
        anchorLat = lat;
        anchorLon = lon;
        anchorMs = ms;
    }

    /** Metres between two near points, on a sphere. */
    static double distance(double lat1, double lon1, double lat2, double lon2) {
        double sinLat = Math.sin(Math.toRadians(lat2 - lat1) / 2);
        double sinLon = Math.sin(Math.toRadians(lon2 - lon1) / 2);
        double h = sinLat * sinLat
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * sinLon * sinLon;
        return 2 * 6371008.8 * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** Direction from the first point to the second, 0 to 360. */
    static double bearing(double lat1, double lon1, double lat2, double lon2) {
        double a = Math.toRadians(lat1);
        double b = Math.toRadians(lat2);
        double d = Math.toRadians(lon2 - lon1);
        double y = Math.sin(d) * Math.cos(b);
        double x = Math.cos(a) * Math.sin(b) - Math.sin(a) * Math.cos(b) * Math.cos(d);
        double degrees = Math.toDegrees(Math.atan2(y, x));
        return (degrees + 360) % 360;
    }
}
