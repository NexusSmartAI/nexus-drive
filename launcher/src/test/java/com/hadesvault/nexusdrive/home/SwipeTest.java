/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SwipeTest {
    @Test
    public void toTheSide() {
        assertEquals(-1, Swipe.direction(-40, 0, 40));
        assertEquals(1, Swipe.direction(60, 39, 40));
    }

    @Test
    public void aShakingFingerIsNoSwipe() {
        assertEquals(0, Swipe.direction(39, 0, 40));
        assertEquals(0, Swipe.direction(0, 0, 40));
    }

    @Test
    public void upAndDownBelongsToScrolling() {
        assertEquals(0, Swipe.direction(5, 200, 40));
        assertEquals(0, Swipe.direction(-60, 60, 40));
    }
}
