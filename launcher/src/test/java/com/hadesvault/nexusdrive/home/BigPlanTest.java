/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BigPlanTest {
    /** The tile on 1280x720, as in the drawing. */
    @Test
    public void namesBesideThePage() {
        BigPlan p = new BigPlan(808, 504, 1, true, false);
        assertBox(p.names, 8, 8, 64, 488);
        assertBox(p.page, 80, 8, 720, 488);
    }

    /** The names are always next to the menu. */
    @Test
    public void mirrored() {
        BigPlan p = new BigPlan(808, 504, 1, true, true);
        assertBox(p.names, 736, 8, 64, 488);
        assertBox(p.page, 8, 8, 720, 488);
    }

    @Test
    public void onePageNeedsNoNames() {
        for (boolean right : new boolean[]{true, false}) {
            BigPlan p = new BigPlan(808, 504, 1, false, right);
            assertNull(p.names);
            assertBox(p.page, 8, 8, 792, 488);
        }
    }

    /** Each name is a key for a finger, also in the lowest tile. */
    @Test
    public void namesAreLargeEnough() {
        for (float density : new float[]{1, 1.5f, 2}) {
            BigPlan p = new BigPlan(Math.round(HomePlan.LEAST_BIG * density), Math.round(220 * density), density, true, false);
            assertTrue(p.names.width >= 48 * density && p.names.height / 2 >= 48 * density);
            assertTrue(p.page.width >= HomePlan.LEAST_WIDTH * density - 1);
        }
    }

    private static void assertBox(HomePlan.Box b, int left, int top, int width, int height) {
        assertEquals(left + " " + top + " " + width + " " + height, b.left + " " + b.top + " " + b.width + " " + b.height);
    }
}
