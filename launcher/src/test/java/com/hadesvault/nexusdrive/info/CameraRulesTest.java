/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.info.InfoKeys.WindowTrial;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class CameraRulesTest {
    @Test
    public void suggestsCameraApps() {
        int best = CameraRules.score("360 Camera", "com.example.avm");
        assertTrue(best > CameraRules.score("Camera", "com.example.camera"));
        assertTrue(CameraRules.score("Camera", "com.example.camera") > 0);
        assertTrue(CameraRules.score("\u5168\u666f", "com.example.x") > 0);
        assertEquals(0, CameraRules.score("Radio", "com.example.radio"));
        assertEquals(0, CameraRules.score(null, null));
    }

    private static final long GAP = CameraRules.AUTO_GAP_MS;

    @Test
    public void opensByItselfOnlyWhenWantedAndNeverAgainAfterItCoveredHome() {
        assertTrue(CameraRules.autoOpen(true, WindowTrial.UNKNOWN, false, 7, 6, 50_000, 900_000));
        assertFalse("switched off", CameraRules.autoOpen(false, WindowTrial.WORKS, false, 7, 6, 50_000, -1));
        assertFalse(CameraRules.autoOpen(true, WindowTrial.FULL_SCREEN, false, 7, 6, 50_000, -1));
    }

    @Test
    public void opensByItselfOnceForEachStartOfHome() {
        assertFalse("same home", CameraRules.autoOpen(true, WindowTrial.WORKS, true, 7, 7, 9 * GAP, 0));
        assertTrue("new home, long after", CameraRules.autoOpen(true, WindowTrial.WORKS, false, 7, 7, 9 * GAP, 0));
        assertFalse("home is pushed out of the memory again and again",
                CameraRules.autoOpen(true, WindowTrial.WORKS, false, 7, 7, GAP - 1, 0));
    }

    @Test
    public void aStartIsKnownWithoutTheBootCountToo() {
        assertTrue("first time", CameraRules.autoOpen(true, WindowTrial.UNKNOWN, false, -1, -1, 50_000, -1));
        assertTrue("the clock began again",
                CameraRules.autoOpen(true, WindowTrial.WORKS, false, -1, -1, 50_000, 60_000));
        assertFalse(CameraRules.autoOpen(true, WindowTrial.WORKS, false, -1, -1, 50_000, 40_000));
    }

    @Test
    public void onlyTwoBadEndsInARowMeanThatTheAppCoversHome() {
        assertEquals("may be CarPlay", WindowTrial.DOUBT, CameraRules.homeWent(WindowTrial.UNKNOWN, 3000));
        assertEquals(WindowTrial.DOUBT, CameraRules.homeWent(WindowTrial.WORKS, 3000));
        assertEquals(WindowTrial.FULL_SCREEN, CameraRules.homeWent(WindowTrial.DOUBT, 3000));
        assertTrue("one chance more", CameraRules.autoOpen(true, WindowTrial.DOUBT, false, 7, 6, 50_000, -1));
    }

    /** Android tells home late that it is hidden: only when the new app is quiet, or after 10 s. */
    @Test
    public void aSlowFullScreenStartIsNoticedToo() {
        for (long since : new long[]{9000, 12000, 19999}) {
            assertEquals(WindowTrial.DOUBT, CameraRules.homeWent(WindowTrial.UNKNOWN, since));
            assertEquals(WindowTrial.FULL_SCREEN, CameraRules.homeWent(WindowTrial.DOUBT, since));
        }
        long late = CameraRules.PROOF_MS + 1000;
        assertEquals("taken back", WindowTrial.DOUBT, CameraRules.homeWent(WindowTrial.WORKS, late));
        assertEquals("too late for a verdict", WindowTrial.DOUBT, CameraRules.homeWent(WindowTrial.DOUBT, late));
        assertEquals(WindowTrial.UNKNOWN, CameraRules.homeWent(WindowTrial.UNKNOWN, late));
        assertEquals("another app, much later", WindowTrial.WORKS,
                CameraRules.homeWent(WindowTrial.WORKS, CameraRules.LATE_MS));
    }

    @Test
    public void theDirectPreviewTriesAgainWithGrowingPausesAndNeverGivesUp() {
        for (String code : new String[]{"taken", "no_camera", "error", "frozen", "something new"}) {
            long last = 0;
            for (int tries = 1; tries < 100; tries++) {
                assertTrue(code, CameraRules.retryPause(code, tries) >= Math.max(5000, last));
                last = CameraRules.retryPause(code, tries);
            }
            assertEquals(code, code.equals("taken") ? 60000 : 15 * 60000, last);
        }
        assertEquals(-1, CameraRules.retryPause("refused", 1));
        assertEquals("looks again soon", 2000, CameraRules.retryPause("reversing", 1));
        assertEquals("only waits for a free camera", 60000, CameraRules.retryPause("busy", 1000));
        assertEquals(5000, CameraRules.retryPause("busy", 1));
    }

    @Test
    public void choosesASmallEnoughSize() {
        int[] vga = {640, 480};
        int[] hd = {1280, 720};
        int[] full = {1920, 1080};
        int[] tiny = {176, 144};
        assertEquals(1, CameraRules.previewSize(Arrays.asList(full, vga, hd, tiny), 600, 400));
        assertEquals("never above the limit", 1, CameraRules.previewSize(Arrays.asList(full, hd, vga), 1900, 1000));
        assertEquals("only large ones", 1, CameraRules.previewSize(Arrays.asList(new int[]{3840, 2160}, full), 10, 10));
        assertEquals(-1, CameraRules.previewSize(Collections.emptyList(), 10, 10));
        assertEquals(-1, CameraRules.previewSize(Arrays.asList(new int[]{0, 0}), 10, 10));
    }

    @Test
    public void wholePictureIsVisible() {
        // Player that is landscape by nature, camera mounted straight.
        assertArrayEquals(new float[]{0.75f, 1, 0}, CameraRules.fit(640, 480, 0, 0, 1600, 900), 0.001f);
        // Phone held upright: the picture is 480x640 there.
        assertArrayEquals(new float[]{1, 0.6667f, 0}, CameraRules.fit(640, 480, 90, 0, 900, 1800), 0.001f);
        // The same phone in landscape: turned back by 90 degrees, 640x480 on a 1600x1200 view.
        float[] f = CameraRules.fit(640, 480, 90, 90, 1600, 1200);
        assertEquals(270, f[2], 0);
        assertEquals(1200, f[0] * 1600, 0.5);
        assertEquals(1600, f[1] * 1200, 0.5);
        assertArrayEquals(new float[]{1, 1, 0}, CameraRules.fit(0, 0, 0, 0, 10, 10), 0);
    }
}
