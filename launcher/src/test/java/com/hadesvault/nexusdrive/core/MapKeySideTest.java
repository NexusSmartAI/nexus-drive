/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MapKeySideTest {
    @Test
    public void nearTheMiddleOfTheScreenOrAtTheRight() {
        assertFalse("menu at the left: the map is the left tile", MapKeySide.left(164, 720, 1280));
        assertTrue("mirrored: it is the right one", MapKeySide.left(396, 720, 1280));
        // With 360 and phone switched off the map has the whole row, and in a mirrored home it begins at the left edge.
        assertFalse(MapKeySide.left(10, 1164, 1280));
        assertFalse(MapKeySide.left(94, 1164, 1280));
        assertFalse("a full screen", MapKeySide.left(0, 1280, 1280));
    }
}
