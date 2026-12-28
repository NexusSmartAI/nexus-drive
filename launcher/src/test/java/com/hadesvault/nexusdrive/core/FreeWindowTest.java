/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FreeWindowTest {
    @Test
    public void freeWindows() {
        assertTrue(FreeWindow.possible(true, false, true));
        assertTrue(FreeWindow.possible(false, true, false));
        assertFalse(FreeWindow.possible(false, true, true));
        assertFalse(FreeWindow.possible(false, false, false));
    }

    @Test
    public void windowStaysOnTheScreen() {
        assertArrayEquals(new int[]{100, 50, 500, 350}, FreeWindow.place(100, 50, 400, 300, 1024, 600, 220));
        assertArrayEquals("grown around the centre", new int[]{90, 40, 310, 260},
                FreeWindow.place(100, 50, 200, 200, 1024, 600, 220));
        assertArrayEquals(new int[]{804, 380, 1024, 600}, FreeWindow.place(900, 500, 124, 100, 1024, 600, 220));
        assertArrayEquals(new int[]{0, 0, 200, 100}, FreeWindow.place(-5, -5, 900, 900, 200, 100, 220));
        assertNull(FreeWindow.place(0, 0, 0, 100, 1024, 600, 220));
    }
}
