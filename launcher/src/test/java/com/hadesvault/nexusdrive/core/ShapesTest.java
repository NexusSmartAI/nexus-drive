/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

/** A path that cannot be read would leave a screen without its picture, so every command of the drawings must be known. */
public class ShapesTest {
    @Test
    public void readsAllCommandsOfTheDrawings() {
        assertNotNull(Shapes.path("M-9.5-3.5a14 14 0 0 1 19 0M-6 1l2 .5H3v-2h1V6c1 1 2 2 3 3s1 1 2 2C1 1 2 2 3 3S-24 107-34 103q1 2 3 4Q0 0 1 1z"));
        assertNotNull(Shapes.path("M0 0 4 4 8 8m1 1 2 2"));
    }

    @Test
    public void refusesWhatItDoesNotKnow() {
        assertThrows(IllegalArgumentException.class, () -> Shapes.path("M0 0T5 5"));
    }

    @Test
    public void readsTheCar() {
        CarArt.check();
    }
}
