/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.View360;

import org.junit.Test;

public class CameraFitTest {
    /** The place for the window of the 360 app on 1280x720, as in the samples. */
    @Test
    public void theUsualCard() {
        CameraFit f = new CameraFit(View360.WINDOW_WIDTH, View360.WINDOW_HEIGHT + 1, false);
        assertEquals(163.8f, f.radius, 0.1f);
        assertEquals(197, f.artY, 0);
        assertEquals(390, f.line);
        assertEquals(449, f.word);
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
