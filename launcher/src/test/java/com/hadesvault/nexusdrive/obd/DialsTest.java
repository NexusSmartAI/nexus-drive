/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The dials of the car and of the trip: their scales and their places. */
public class DialsTest {
    @Test
    public void scales() {
        assertEquals(0.5, DialFace.COOLANT.part(88), 0.001);
        assertEquals(0.62, DialFace.TANK.part(62), 0.001);
        assertEquals("no further than the end", 1, DialFace.ENGINE.part(9000), 0);
        assertEquals(0, DialFace.BATTERY.part(3), 0);
    }

    @Test
    public void unknownIsNotTheBeginningOfTheScale() {
        for (DialFace f : DialFace.values()) assertTrue(f.name(), Float.isNaN(f.part(Double.NaN)));
    }

    @Test
    public void eachFaceHasASignOrAWord() {
        for (DialFace f : DialFace.values()) assertTrue(f.name(), (f.sign == 0) != (f.word == 0));
        assertNotNull(DialFace.of(Metric.COOLANT));
    }

    @Test
    public void lessDialsInANarrowCard() {
        assertEquals(4, new DialRow(6, 587, 128, 1).count);
        assertEquals(4, new DialRow(4, 460, 122, 1).count);
        assertEquals(3, new DialRow(4, 356, 100, 1).count);
        assertEquals(1, new DialRow(4, 90, 98, 1).count);
        DialRow row = new DialRow(4, 587, 128, 1);
        for (int i = 1; i < row.count; i++) assertTrue(row.x(i) - row.x(i - 1) > 2 * row.radius);
    }

    @Test
    public void averageGoesFirstWhenTheTripHasLittleRoom() {
        TripPlan wide = new TripPlan(587, 128, 1);
        assertEquals("as in the drawing", 66, wide.left, 0.5);
        assertEquals(587 - 66, wide.right, 0.5);
        assertEquals(293.5, wide.middle, 0.5);
        assertEquals(277, wide.barWidth, 0.5);
        TripPlan narrow = new TripPlan(356, 100, 1);
        assertTrue(Float.isNaN(narrow.right));
        assertTrue(narrow.barLeft > narrow.leftLine);
        assertTrue(narrow.barLeft + narrow.barWidth < 356);
    }
}
