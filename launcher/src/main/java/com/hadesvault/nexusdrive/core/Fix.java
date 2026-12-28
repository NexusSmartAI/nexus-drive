/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** One position. Never changed after it was made, so it can be passed between threads. */
public final class Fix {
    /** After this time the speed must not be shown any more. */
    public static final long STALE_MS = 3000;

    public final double latitude;
    public final double longitude;
    /** Metres per second with standing-still noise already removed; NaN when unknown. */
    public final float speed;
    /** Degrees clockwise from north, 0 to 360; NaN when unknown, for example when standing. */
    public final float bearing;
    /** Metres; NaN when unknown. */
    public final float accuracy;
    /** Time of the fix on the SystemClock.elapsedRealtime() scale. */
    public final long elapsedMs;
    /** Clock time that the receiver gave with it, in ms; 0 when unknown. The player's own clock may be wrong. */
    public final long utcMs;

    public Fix(double latitude, double longitude, float speed, float bearing, float accuracy, long elapsedMs) {
        this(latitude, longitude, speed, bearing, accuracy, elapsedMs, 0);
    }

    private Fix(double latitude, double longitude, float speed, float bearing, float accuracy, long elapsedMs,
            long utcMs) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.speed = speed;
        this.bearing = bearing;
        this.accuracy = accuracy;
        this.elapsedMs = elapsedMs;
        this.utcMs = utcMs;
    }

    /** The same fix with the receiver's clock time. */
    public Fix withTime(long utc) {
        return new Fix(latitude, longitude, speed, bearing, accuracy, elapsedMs, Math.max(0, utc));
    }

    public boolean isFresh(long nowElapsedMs) {
        long age = nowElapsedMs - elapsedMs;
        return age >= 0 && age <= STALE_MS;
    }
}
