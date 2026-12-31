/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;

import com.hadesvault.nexusdrive.core.Fix;

import org.junit.Test;

public class HeadingTest {
    private final Heading heading = new Heading();
    private long now = 100_000;

    private int drive(float speed, float bearing, float accuracy) {
        now += 1000;
        heading.add(new Fix(0, 0, speed, bearing, accuracy, now));
        return heading.step();
    }

    @Test
    public void eightDirections() {
        assertEquals(Heading.UNKNOWN, heading.step());
        for (int i = 0; i < 8; i++) assertEquals(i, drive(10, i * 45, 5));
        assertEquals("north from both sides", 0, drive(10, 350, 5));
    }

    @Test
    public void doesNotGoToAndFroAtAnEdge() {
        assertEquals(0, drive(10, 10, 5));
        assertEquals(0, drive(10, 25, 5));
        assertEquals(1, drive(10, 30, 5));
        assertEquals(1, drive(10, 20, 5));
    }

    @Test
    public void standingAndPoorPositionsSayNothing() {
        assertEquals(2, drive(10, 90, 5));
        assertEquals(2, drive(0, 200, 5));
        assertEquals(2, drive(10, 200, 200));
        assertEquals(2, drive(10, Float.NaN, 5));
    }

    @Test
    public void unknownAfterAPause() {
        assertEquals(2, drive(10, 90, 5));
        now += 60_000;
        assertEquals(Heading.UNKNOWN, drive(0, 90, 5));
    }
}
