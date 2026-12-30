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
    /** Beside the window of the 360 app on 1280x720. */
    @Test
    public void everythingFitsIntoTheDrawing() {
        PhoneFit f = new PhoneFit(256, 487, true);
        assertTrue(f.tall && f.hint && f.buttons && f.song && f.previous);
        assertEquals(104, f.icon);
    }

    @Test
    public void withoutMusicThereAreNoButtons() {
        PhoneFit f = new PhoneFit(256, 487, false);
        assertFalse(f.buttons || f.song);
        assertTrue(f.tall && f.hint);
    }

    @Test
    public void aNarrowCardLeavesOutPrevious() {
        assertFalse(new PhoneFit(150, 400, true).previous);
        assertTrue(new PhoneFit(216, 400, true).previous);
    }

    /** The app can be opened from every card; the music gives way first. */
    @Test
    public void nothingIsHigherThanTheCard() {
        for (int h = HEIGHT; h < 700; h++) {
            for (int w = 144; w < 600; w += 40) {
                for (boolean music : new boolean[]{true, false}) {
                    PhoneFit f = new PhoneFit(w, h, music);
                    int texts = 72 + (f.hint ? 26 : 0);
                    int used = (f.tall ? f.icon + PhoneFit.GAP + texts : Math.max(f.icon, texts))
                            + (f.buttons ? PhoneFit.BUTTONS : 0) + (f.song ? PhoneFit.SONG : 0) + 2 * PhoneFit.GAP;
                    assertTrue(w + "x" + h + " uses " + used, used <= h);
                    assertTrue(f.icon >= 44 && f.icon <= w);
                }
            }
        }
    }

    private static final int HEIGHT = 100;
}
