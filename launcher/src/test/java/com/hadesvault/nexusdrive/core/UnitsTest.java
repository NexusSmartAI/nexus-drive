/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;

import com.hadesvault.nexusdrive.R;

import org.junit.Test;

public class UnitsTest {
    private final Units metric = new Units(Units.Speed.KMH, Units.Temperature.CELSIUS);
    private final Units imperial = new Units(Units.Speed.MPH, Units.Temperature.FAHRENHEIT);

    @Test
    public void unknownIsADashNeverZero() {
        assertEquals(Units.DASH, metric.speed(Double.NaN));
        assertEquals(Units.DASH, metric.temperature(Double.NaN));
        assertEquals(Units.DASH, metric.distance(Double.POSITIVE_INFINITY));
        assertEquals(Units.DASH, Units.number(Double.NaN, 1));
    }

    @Test
    public void converts() {
        assertEquals("100", metric.speed(27.7778));
        assertEquals("62", imperial.speed(27.7778));
        assertEquals("86", imperial.temperature(30));
        assertEquals(R.string.core_unit_mph, imperial.speedLabel());
    }

    @Test
    public void distances() {
        assertEquals("230", metric.distance(234));
        assertEquals(R.string.core_unit_m, metric.distanceLabel(234));
        assertEquals("1.2", metric.distance(1234));
        assertEquals("12", metric.distance(12340));
        assertEquals("1.0", imperial.distance(1609.344));
        assertEquals(R.string.core_unit_mi, imperial.distanceLabel(1609));
    }

    @Test
    public void noNegativeZero() {
        assertEquals("0.0", Units.number(-0.01, 1));
        assertEquals("-0.5", Units.number(-0.5, 1));
        assertEquals("0", metric.temperature(-0.2));
    }
}
