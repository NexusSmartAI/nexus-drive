/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HomeRulesTest {
    @Test
    public void minuteScaleStaysInsideItsWidth() {
        float[] marks = new float[MinuteScale.MARKS * 4];
        MinuteScale.lines(marks, 600, 50, 4, 8, 2);
        assertEquals(1, marks[0], 0.01);
        assertEquals(599, marks[marks.length - 4], 0.01);
        assertEquals(42, marks[3], 0.01);
        assertEquals(46, marks[7], 0.01);
        assertEquals(1, MinuteScale.lit(0));
        assertEquals(60, MinuteScale.lit(59));
        assertEquals(60, MinuteScale.lit(99));
    }

    @Test
    public void otherHomeApps() {
        String own = "com.hadesvault.nexusdrive";
        assertTrue(HomeApps.usable("com.maker.launcher", "com.maker.launcher.Main", 0, own));
        assertFalse(HomeApps.usable(own, own + ".home.HomeActivity", 0, own));
        assertFalse(HomeApps.usable("com.android.settings", "com.android.settings.FallbackHome", 0, own));
        assertFalse(HomeApps.usable("com.x", "com.x.Main", -1000, own));
    }
}
