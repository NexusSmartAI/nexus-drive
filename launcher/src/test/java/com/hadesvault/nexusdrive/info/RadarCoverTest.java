/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;

import org.junit.Test;

public class RadarCoverTest {
    @Test
    public void wordsAreReadableOverEachPartOfTheCarInAllThemes() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            int veil = Palette.mix(p.screen0, p.screen1, 0.5f);
            // The car, its lightest part, the rings of its cameras, the lanes, and the empty field.
            for (int back : new int[]{p.other0, p.otherMiddle, p.edge, Palette.mix(p.screen0, p.text, 0.3f), p.screen0, p.screen1}) {
                int seen = Palette.mix(back, veil, RadarCover.DIM);
                assertTrue(theme + " words", Palette.contrast(p.text, seen) >= 7);
                // The label that stands for the button in a low card.
                assertTrue(theme + " label", Palette.contrast(p.accentText, seen) >= 3);
            }
            assertTrue(theme + " label on the field", Palette.contrast(p.accentText, p.screen1) >= 4.5);
        }
    }

    /** The car of a Radar that watches is white with lit cameras. This one must look switched off beside it. */
    @Test
    public void theCarIsFarFromALiveOne() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            int seen = Palette.mix(p.otherMiddle, Palette.mix(p.screen0, p.screen1, 0.5f), RadarCover.DIM);
            assertTrue(theme.name(), Palette.contrast(p.ownMiddle, seen) >= 7);
        }
    }
}
