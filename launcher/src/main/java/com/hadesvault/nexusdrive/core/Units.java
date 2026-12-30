/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import com.hadesvault.nexusdrive.R;

import java.util.Locale;

/**
 * Turns metric values into the text the user wants. A value that is unknown (NaN or infinite) becomes a dash.
 * These methods allocate: call them when a value changes, never while drawing.
 */
public final class Units {
    public enum Speed { KMH, MPH }

    public enum Temperature { CELSIUS, FAHRENHEIT }

    public static final String DASH = "\u2013";

    private final Speed speed;
    private final Temperature temperature;

    public Units(Speed speed, Temperature temperature) {
        this.speed = speed;
        this.temperature = temperature;
    }

    /** The units chosen now. Listen to CoreKeys.SPEED_UNIT and TEMPERATURE_UNIT for changes. */
    public static Units of(Settings settings) {
        return new Units(settings.get(CoreKeys.SPEED_UNIT), settings.get(CoreKeys.TEMPERATURE_UNIT));
    }

    /** Speed in the user's unit, or NaN. */
    public double speedValue(double metresPerSecond) {
        return metresPerSecond * (speed == Speed.KMH ? 3.6 : 2.2369362920544);
    }

    public String speed(double metresPerSecond) {
        return whole(speedValue(metresPerSecond));
    }

    /** String resource with the name of the speed unit. */
    public int speedLabel() {
        return speed == Speed.KMH ? R.string.core_unit_kmh : R.string.core_unit_mph;
    }

    public double temperatureValue(double celsius) {
        return temperature == Temperature.CELSIUS ? celsius : celsius * 9 / 5 + 32;
    }

    public String temperature(double celsius) {
        return whole(temperatureValue(celsius));
    }

    public int temperatureLabel() {
        return temperature == Temperature.CELSIUS ? R.string.core_unit_celsius : R.string.core_unit_fahrenheit;
    }

    /** A distance; its unit is distanceLabel() for the same value. Follows the speed unit. */
    public String distance(double metres) {
        if (!known(metres)) return DASH;
        if (speed == Speed.KMH) {
            return metres < 1000 ? whole(Math.round(metres / 10) * 10) : large(metres / 1000);
        }
        double feet = metres * 3.280839895;
        return feet < 1000 ? whole(Math.round(feet / 50) * 50) : large(metres / 1609.344);
    }

    public int distanceLabel(double metres) {
        if (speed == Speed.KMH) return metres < 1000 ? R.string.core_unit_m : R.string.core_unit_km;
        return metres * 3.280839895 < 1000 ? R.string.core_unit_ft : R.string.core_unit_mi;
    }

    /** A number with a fixed count of decimals (0 to 3), or a dash. */
    public static String number(double value, int decimals) {
        if (!known(value)) return DASH;
        int d = Math.max(0, Math.min(3, decimals));
        if (d == 0 && Math.abs(value) < 1e15) {
            // Most values are whole numbers, some of them new each second; format() is slow. Half is rounded away from zero, as there.
            double size = Math.abs(value);
            long n = (long) size;
            if (size - n >= 0.5) n++;
            return Long.toString(value < 0 ? -n : n);
        }
        String s = String.format(Locale.ROOT, "%." + d + "f", value);
        // "-0" and "-0.0" look like a fault.
        return s.startsWith("-") && s.matches("-0(\\.0+)?") ? s.substring(1) : s;
    }

    private static String whole(double value) {
        return known(value) ? Long.toString(Math.round(value)) : DASH;
    }

    private static String large(double value) {
        return number(value, value < 9.95 ? 1 : 0);
    }

    private static boolean known(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }
}
