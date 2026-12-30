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
    /** Trial, Privacy and About stand below the edge of the list on a screen of 720 pixels. */
    @Test
    public void theChosenSectionCanAlwaysBeSeen() {
        assertEquals("above the edge nothing moves", 0, SettingsActivity.see(0, 64, 128, 548));
        assertEquals("by whole lines", 192, SettingsActivity.see(0, 640, 704, 548));
        assertEquals("already seen", 200, SettingsActivity.see(200, 640, 704, 548));
        assertEquals("above", 64, SettingsActivity.see(200, 64, 128, 548));
        assertEquals("higher than the list", 64, SettingsActivity.see(0, 64, 164, 50));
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
