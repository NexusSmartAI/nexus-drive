package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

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

    @Test
    public void freeWindows() {
        assertTrue(CameraRules.freeWindows(true, false, true));
        assertTrue(CameraRules.freeWindows(false, true, false));
        assertFalse(CameraRules.freeWindows(false, true, true));
        assertFalse(CameraRules.freeWindows(false, false, false));
    }

    @Test
    public void windowStaysOnTheScreen() {
        assertArrayEquals(new int[]{100, 50, 500, 350}, CameraRules.window(100, 50, 400, 300, 1024, 600, 220));
        assertArrayEquals("grown around the centre", new int[]{90, 40, 310, 260},
                CameraRules.window(100, 50, 200, 200, 1024, 600, 220));
        assertArrayEquals(new int[]{804, 380, 1024, 600}, CameraRules.window(900, 500, 124, 100, 1024, 600, 220));
        assertArrayEquals(new int[]{0, 0, 200, 100}, CameraRules.window(-5, -5, 900, 900, 200, 100, 220));
        assertNull(CameraRules.window(0, 0, 0, 100, 1024, 600, 220));
    }

    @Test
    public void opensByItselfOncePerStart() {
        assertTrue(CameraRules.autoOpen(true, 7, 6));
        assertFalse(CameraRules.autoOpen(true, 7, 7));
        assertFalse(CameraRules.autoOpen(false, 7, 6));
        assertFalse("unknown start", CameraRules.autoOpen(true, -1, 6));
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
