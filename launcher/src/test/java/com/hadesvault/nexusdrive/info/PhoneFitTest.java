/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhoneFitTest {
    /** The page in the side tile on 1280x720, above the dots. */
    @Test
    public void theUsualCard() {
        PhoneFit f = new PhoneFit(364, 452, false);
        assertEquals(1.1f, f.scale, 0.02f);
        assertEquals(182, f.artX, 0);
        assertEquals(179.5f, f.artY, 0);
        assertEquals(355, f.line);
        assertEquals(0, f.keys);
        assertEquals(397, f.first);
        assertEquals(425, f.second);
    }

    @Test
    public void withMusicTheDrawingMakesRoom() {
        PhoneFit f = new PhoneFit(364, 452, true);
        assertTrue(f.keys > f.line && f.previous);
        assertTrue(f.scale > 0.8f && f.scale < 1.05f);
        assertEquals(397, f.first);
    }

    @Test
    public void aNarrowCardLeavesOutPrevious() {
        assertFalse(new PhoneFit(174, 302, true).previous);
        assertTrue(new PhoneFit(224, 394, true).previous);
    }

    /** The app can be opened from every card; the drawing gives way first, and then the music. */
    @Test
    public void nothingOverlapsInAnyCard() {
        for (int h = 100; h < 700; h++) {
            for (int w = 144; w < 600; w += 40) {
                for (boolean music : new boolean[]{true, false}) {
                    PhoneFit f = new PhoneFit(w, h, music);
                    String card = w + "x" + h + " " + music;
                    assertTrue(card, f.second > f.first + 21 && f.second + 5 <= h);
                    // The letters of the first line are 16 high, with their accents about 20.
                    int above = f.first - 20;
                    if (f.keys > 0) {
                        assertTrue(card, f.keys >= 0 && f.keys + PhoneFit.KEY <= above);
                        assertTrue(card, (f.previous ? PhoneFit.THREE_KEYS : 2 * PhoneFit.KEY + 8) <= w);
                        above = f.keys;
                    }
                    assertTrue(card, f.line <= above);
                    if (f.scale == 0) continue;
                    assertTrue(card, f.artY - f.scale * PhoneArt.HALF_HEIGHT >= 0);
                    assertTrue(card, f.artY + f.scale * PhoneArt.HALF_HEIGHT < f.line);
                    assertTrue(card, f.scale * PhoneArt.HALF_WIDTH < w / 2f);
                }
            }
        }
    }
}
