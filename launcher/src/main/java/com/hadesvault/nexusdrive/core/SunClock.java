/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Tells whether the sun is down. Uses the common low-precision solar position formula, good to a few minutes. */
public final class SunClock {
    /** Sunrise and sunset: upper edge of the sun, with normal refraction. */
    private static final double HORIZON_DEGREES = -0.833;
    private static final double J2000_MILLIS = 946728000000.0;

    private SunClock() {
    }

    public static boolean isNight(double latitude, double longitude, long utcMillis) {
        return elevation(latitude, longitude, utcMillis) < HORIZON_DEGREES;
    }

    /** Height of the sun above the horizon in degrees. */
    public static double elevation(double latitude, double longitude, long utcMillis) {
        double days = (utcMillis - J2000_MILLIS) / 86400000.0;
        double meanAnomaly = Math.toRadians(357.529 + 0.98560028 * days);
        double meanLongitude = 280.459 + 0.98564736 * days;
        double eclipticLongitude = Math.toRadians(meanLongitude
                + 1.915 * Math.sin(meanAnomaly) + 0.020 * Math.sin(2 * meanAnomaly));
        double tilt = Math.toRadians(23.439 - 0.00000036 * days);
        double rightAscension = Math.atan2(Math.cos(tilt) * Math.sin(eclipticLongitude), Math.cos(eclipticLongitude));
        double declination = Math.asin(Math.sin(tilt) * Math.sin(eclipticLongitude));
        double siderealDegrees = 280.46061837 + 360.98564736629 * days + longitude;
        double hourAngle = Math.toRadians(siderealDegrees) - rightAscension;
        double lat = Math.toRadians(latitude);
        return Math.toDegrees(Math.asin(Math.sin(lat) * Math.sin(declination)
                + Math.cos(lat) * Math.cos(declination) * Math.cos(hourAngle)));
    }
}
