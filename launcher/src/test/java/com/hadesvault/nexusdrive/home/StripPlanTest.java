/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.home.HomePlan.Box;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import org.junit.Test;

import java.util.EnumSet;
import java.util.Set;

public class StripPlanTest {
    private static StripPlan strip(HomePlan p) {
        return new StripPlan(p, 1);
    }

    private static HomePlan plan(int w, int h, boolean right, Set<Place> shown) {
        return HomePlan.of(w, h, 1, shown, right, 0, 0);
    }

    /** The car data can be switched off; then the date must not run through the ring. */
    @Test
    public void theDateNeverMeetsTheRing() {
        for (int[] z : new int[][]{{1280, 720}, {1024, 600}, {800, 480}}) {
            for (boolean right : new boolean[]{false, true}) {
                for (Place hidden : Place.values()) {
                    if (hidden == Place.SPEED) continue;
                    HomePlan p = plan(z[0], z[1], right, EnumSet.complementOf(EnumSet.of(hidden)));
                    StripPlan s = strip(p);
                    Box ring = p.box(Place.SPEED);
                    String what = z[0] + " " + right + " without " + hidden + ": " + s.date + " ring " + ring.left + "+" + ring.height;
                    int end = ring.left + ring.height;
                    assertTrue(what, s.date >= end + 16 || s.date >= 0 && s.date < ring.left - 200);
                    // "18:12" is about 84 wide.
                    if (hidden != Place.WEATHER) assertTrue(what, s.clock + 84 <= ring.left + 6 || s.clock > end);
                    assertTrue(what, s.end > s.date && s.end <= p.content.width);
                }
            }
        }
    }

    @Test
    public void asOnTheSamples() {
        HomePlan p = plan(1280, 720, false, EnumSet.allOf(Place.class));
        StripPlan s = strip(p);
        assertEquals(2, s.clock);
        assertEquals(p.box(Place.OBD).left + 16, s.date);
        assertEquals(1183, s.end);
        StripPlan mirrored = strip(plan(1280, 720, true, EnumSet.allOf(Place.class)));
        assertTrue("the car data is at the left now", mirrored.date < mirrored.clock);
    }

    @Test
    public void withoutTheRingTheDateFollowsTheClock() {
        assertEquals(-1, strip(plan(1280, 720, false, EnumSet.complementOf(EnumSet.of(Place.SPEED)))).date);
        assertEquals("upright", -1, strip(plan(600, 1024, false, EnumSet.allOf(Place.class))).date);
    }
}
