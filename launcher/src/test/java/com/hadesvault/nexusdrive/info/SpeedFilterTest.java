/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Fix;

import org.junit.Test;

public class SpeedFilterTest {
    private static final float NAN = Float.NaN;
    private static final double METRE = 1 / 111195.0;
    private final SpeedFilter filter = new SpeedFilter();
    private long time = 1000;

    private Fix at(double metresNorth, float speed, float accuracy) {
        time += 1000;
        return filter.accept(6.9 + metresNorth * METRE, 79.86, speed, NAN, accuracy, time);
    }

    @Test
    public void usesTheReceiversSpeed() {
        assertEquals(20f, at(0, 20, 5).speed, 0);
        assertEquals(20f, at(500, 20, 5).speed, 0);
    }

    @Test
    public void standingNoiseIsZeroWithTwoLimits() {
        assertEquals(0f, at(0, 0.6f, 5).speed, 0);
        assertEquals(0.9f, at(0, 0.9f, 5).speed, 0);
        assertEquals(0.6f, at(0, 0.6f, 5).speed, 0);
        assertEquals(0f, at(0, 0.3f, 5).speed, 0);
        assertEquals(0f, at(0, 0.6f, 5).speed, 0);
    }

    @Test
    public void derivesOnlyWhenAbsent() {
        assertTrue(Float.isNaN(at(0, NAN, 5).speed));
        Fix f = at(15, NAN, 5);
        assertEquals(15f, f.speed, 0.1);
        assertEquals(0f, f.bearing, 0.5);
        assertEquals(0f, at(15.5, NAN, 5).speed, 0);
    }

    @Test
    public void derivedSpeedNeedsGoodPositions() {
        at(0, NAN, 5);
        assertTrue(Float.isNaN(at(20, NAN, 80).speed));
        // The bad position is not used as a start either.
        assertTrue(Float.isNaN(at(40, NAN, 5).speed));
        assertEquals(20f, at(60, NAN, 5).speed, 0.1);
        assertTrue("a jump is not a speed", Float.isNaN(at(9000, NAN, 5).speed));
        time += 60000;
        assertTrue("a long gap gives no speed", Float.isNaN(at(9100, NAN, 5).speed));
        assertTrue(Float.isNaN(at(9110, NAN, NAN).speed));
    }

    @Test
    public void fastFixesKeepTheDerivedSpeed() {
        filter.accept(6.9, 79.86, NAN, NAN, 5, 1000);
        filter.accept(6.9 + 10 * METRE, 79.86, NAN, NAN, 5, 2000);
        Fix f = filter.accept(6.9 + 12 * METRE, 79.86, NAN, NAN, 5, 2200);
        assertEquals(10f, f.speed, 0.1);
    }

    @Test
    public void impossibleSpeedIsNotShown() {
        assertTrue(Float.isNaN(at(0, 500, 5).speed));
        assertTrue(Float.isNaN(at(9000, Float.POSITIVE_INFINITY, 5).speed));
        assertTrue(Float.isNaN(at(0, -1, 5).speed));
    }

    @Test
    public void refusesBadPositions() {
        assertNull(filter.accept(NAN, 79, 1, 1, 1, 1));
        assertNull(filter.accept(91, 79, 1, 1, 1, 1));
        assertNull(filter.accept(6, 181, 1, 1, 1, 1));
        assertNull(filter.accept(0, 0, 1, 1, 1, 1));
        assertNotNull(filter.accept(6, 79, 1, 1, 1, 10));
        assertNull("not newer", filter.accept(6, 79, 1, 1, 1, 10));
        filter.reset();
        assertNotNull(filter.accept(6, 79, 1, 1, 1, 10));
    }

    @Test
    public void bearingOnlyWhileMoving() {
        assertTrue(Float.isNaN(filter.accept(6, 79, 0, 90, 5, 1).bearing));
        assertEquals(90f, filter.accept(6, 79, 10, 90, 5, 2).bearing, 0);
        assertEquals(0f, filter.accept(6, 79, 10, 360, 5, 3).bearing, 0);
        assertTrue(Float.isNaN(filter.accept(6, 79, 10, -5, 5, 4).bearing));
    }

    @Test
    public void geometry() {
        assertEquals(111195, SpeedFilter.distance(6, 80, 7, 80), 5);
        assertEquals(90, SpeedFilter.bearing(0, 80, 0, 81), 0.01);
        assertEquals(270, SpeedFilter.bearing(0, 81, 0, 80), 0.01);
        assertTrue(SpeedFilter.distance(0, 179.9999, 0, -179.9999) < 30);
    }
}
