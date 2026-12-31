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
public class RingTest {
    /** Sizes of the card and of the tile on the screens that count, in pixels: width, height, density, middle, tile. */
    private static final float[][] CARDS = {
            {370, 202, 1, 124, 147}, {286, 178, 1, 110, 122}, {252, 154, 1, 100, 98}, {500, 202, 1, 124, 147}};

    @Test
    public void asInTheDrawing() {
        RingPlan p = new RingPlan(370, 202, 1, 124, 147);
        assertEquals(1, p.k, 0.01);
        assertEquals(1, p.compass, 0.01);
        assertEquals("the compass stands 290 to the right of the card", 290, p.compassX, 1);
    }

    @Test
    public void compassStaysBesideTheRingAndInTheTile() {
        for (float[] c : CARDS) {
            RingPlan p = new RingPlan(c[0], c[1], c[2], c[3], c[4]);
            float r = RingPlan.COMPASS * p.compass;
            assertTrue("clear of the ring", p.compassX - r > p.x + 101 * p.k);
            assertTrue("inside", p.compassX + r < c[0]);
            assertTrue("inside the tile", 2 * r < c[4]);
        }
    }

    @Test
    public void noRoomNoCompass() {
        assertEquals(0, new RingPlan(202, 202, 1, 124, 147).compass, 0);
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
