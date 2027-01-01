/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class KeyPlanTest {
    /** The field for the map on 1280x720, as in the samples. */
    @Test
    public void oneAboveTheOther() {
        KeyPlan k = new KeyPlan(520, 392, false);
        assertTrue(k.zoom);
        assertEquals(10, k.plusSide);
        assertEquals(10, k.minusSide);
        assertEquals(82, k.minusTop);
    }

    /** On 800x480 there is room only for two rows of keys. Minus is the left one also in the mirrored home screen. */
    @Test
    public void sideBySideInALowMap() {
        KeyPlan k = new KeyPlan(336, 208, false);
        assertTrue(k.zoom && k.minusTop == KeyPlan.EDGE);
        assertTrue("from the right", k.minusSide > k.plusSide);
        KeyPlan mirrored = new KeyPlan(336, 208, true);
        assertTrue("from the left", mirrored.minusSide < mirrored.plusSide);
    }

    @Test
    public void keysNeverTouchEachOther() {
        for (int h = 90; h < 700; h++) {
            KeyPlan k = new KeyPlan(336, h, false);
            int navigation = h - KeyPlan.EDGE - KeyPlan.KEY;
            if (k.zoom) assertTrue("" + h, k.minusTop + KeyPlan.KEY + KeyPlan.GAP <= navigation);
        }
        assertFalse(new KeyPlan(336, 120, false).zoom);
        assertFalse("too narrow for two", new KeyPlan(140, 208, false).zoom);
    }

    /** The map on 1280x720: the plate of a warning stands above the wide key, and the car above the plate. */
    @Test
    public void theNameOfTheAppWhereThereIsRoom() {
        KeyPlan k = new KeyPlan(720, 488, false);
        assertTrue(k.wide);
        assertEquals("as in the drawing", 318, k.lowest, 0);
        assertEquals(360, k.carX(720), 0);
        assertFalse(new KeyPlan(559, 384, false).wide);
    }

    /** The mark of the car is about 20 to each side of this place. */
    @Test
    public void neitherKeysNorPlateCoverTheCar() {
        assertEquals("the samples", 260, new KeyPlan(520, 392, false).carX(520), 0);
        assertTrue("as before on the samples", new KeyPlan(520, 392, false).lowest > 0.6f * 392);
        assertTrue(new KeyPlan(336, 208, false).lowest <= 208 - 110 - 20);
        for (int w = 160; w < 700; w += 9) {
            for (int h = 100; h < 500; h += 9) {
                KeyPlan k = new KeyPlan(w, h, false);
                float x = k.carX(w);
                assertTrue(w + " " + h, x > 0 && x <= w / 2f);
                if (w >= 230) assertTrue(w + " " + h, x + 20 <= w - k.taken);
                assertEquals("mirrored", w - x, new KeyPlan(w, h, true).carX(w), 0.01f);
            }
        }
    }
}
