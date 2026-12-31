/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.radar.ui.CarScene;

import org.junit.Test;

public class RadarCoverTest {
    /** The brightest that the car can be under the words: white, with the ground laid over it. */
    private static int brightest() {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ground = CarScene.GROUND >> shift & 255;
            out = out << 8 | Math.round(255 * (1 - RadarCover.DIM) + ground * RadarCover.DIM);
        }
        return out;
    }

    @Test
    public void wordsAreReadableOverEachPartOfTheCar() {
        for (int back : new int[]{brightest(), CarScene.GROUND}) {
            assertTrue(Palette.contrast(CarScene.TEXT, back) >= 7);
            // The label that stands for the button in a low card.
            assertTrue(Palette.contrast(RadarCover.OVER.accentText, back) >= 4.5);
        }
        assertTrue(Palette.contrast(RadarCover.OVER.text, RadarCover.OVER.raised) >= 7);
    }
}
