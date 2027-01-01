/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.RadarNews;

import org.junit.Test;

/** The ring of the speed: where it and the compass stand, and where a warning lights up. */
public class SpeedPlanTest {
    /** Sizes of the card on the screens that count, in pixels: width, height, density. */
    private static final float[][] CARDS = {{416, 128, 1}, {325, 104, 1}, {252, 100, 1}, {587, 128, 1}, {1013, 128, 1}, {400, 180, 1}};

    @Test
    public void asInTheDrawing() {
        SpeedPlan p = new SpeedPlan(416, 128, 1);
        assertEquals(1, p.k, 0);
        assertEquals(5, p.left, 0.1);
        assertEquals(6, p.top, 0);
        assertEquals(245, p.width, 0);
        assertEquals(116, p.height, 0);
        assertEquals(1, p.compass, 0.01);
        assertEquals("the compass stands 345 to the right of the card", 345, p.compassX, 1);
    }

    @Test
    public void compassStaysBesideTheDialAndInTheTile() {
        for (float[] c : CARDS) {
            SpeedPlan p = new SpeedPlan(c[0], c[1], c[2]);
            float r = SpeedPlan.COMPASS * p.compass;
            assertTrue("there is one", r >= 28);
            assertTrue("clear of the dial", p.compassX - r > p.left + p.width + 4);
            assertTrue("inside", p.left >= 0 && p.compassX + r < c[0]);
            assertTrue("inside the tile", 2 * r < c[1] && p.top >= 0 && p.top + p.height <= c[1]);
            assertTrue("room for three digits", p.width >= 1.49f * p.height);
        }
    }

    @Test
    public void noRoomNoCompass() {
        SpeedPlan p = new SpeedPlan(202, 128, 1);
        assertEquals(0, p.compass, 0);
        assertEquals("the dial stands in the middle", 101, p.x, 0.01);
        assertTrue(p.left >= 0 && p.left + p.width <= 202);
    }

    /** Zero begins at the gap below, half of the scale is in the middle above, and the end is on the other side of the gap. */
    @Test
    public void theLightRunsOverTheTop() {
        SpeedPlan p = new SpeedPlan(416, 128, 1);
        float[] half = p.at(0.5f);
        assertEquals(p.x, half[0], 0.1);
        assertEquals(p.y - p.radius, half[1], 0.1);
        float[] end = p.at(1);
        assertEquals(p.y + p.radius, end[1], 0.1);
        assertEquals("the gap is in the middle", p.x - p.startX(), end[0] - p.x, 0.1);
        float[] quarter = p.at(0.25f);
        assertTrue("at the left end", quarter[0] < p.x - p.straight);
        float before = p.at(0)[0];
        for (int i = 1; i <= 100; i++) {
            float[] parts = p.parts(i / 100f);
            assertTrue("no part begins before the one below it has ended", parts[1] == 0 || parts[2] == 0 || parts[1] > 179.9f);
        }
        assertEquals(p.startX(), before, 0.01);
    }

    /** The sides are those of the car. Nothing in the class can know on which side the driver sits, so nothing can turn them. */
    @Test
    public void warningIsOnTheSideOfTheCar() {
        assertEquals(0, SpeedView.angle(RadarNews.Side.FRONT), 0);
        assertEquals(90, SpeedView.angle(RadarNews.Side.RIGHT), 0);
        assertEquals(180, SpeedView.angle(RadarNews.Side.REAR), 0);
        assertEquals(-90, SpeedView.angle(RadarNews.Side.LEFT), 0);
        assertTrue("an unknown side lights nothing", Float.isNaN(SpeedView.angle(RadarNews.Side.UNKNOWN)));
    }
}
