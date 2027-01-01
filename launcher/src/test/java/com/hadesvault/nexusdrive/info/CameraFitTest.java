/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CameraFitTest {
    /** The page in the side tile on 1280x720, above the dots. */
    @Test
    public void theUsualCard() {
        CameraFit f = new CameraFit(364, 452, false);
        assertEquals(161.5f, f.radius, 0.1f);
        assertEquals(179.5f, f.artY, 0);
        assertEquals(355, f.line);
        assertEquals(414, f.word);
    }

    @Test
    public void nothingOverlapsInAnyCard() {
        for (int h = 100; h < 700; h++) {
            for (int w = 144; w < 600; w += 40) {
                for (boolean note : new boolean[]{true, false}) {
                    CameraFit f = new CameraFit(w, h, note);
                    String card = w + "x" + h + " " + note;
                    // The large word is 22 high; the note has room for one line at least.
                    assertTrue(card, f.word - 22 >= f.line && f.word - 22 >= 0);
                    assertTrue(card, (note ? f.note : f.word) + 5 <= h);
                    if (f.radius == 0) continue;
                    assertTrue(card, f.artY - f.radius >= 0 && f.artY + f.radius < f.line && 2 * f.radius < w);
                }
            }
        }
    }
}
