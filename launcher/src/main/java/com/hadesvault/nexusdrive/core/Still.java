/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * The part of a screen, or of one card, that never moves. It is drawn once into the picture behind the screen, see StillView,
 * and not on the main thread. So it may hold only values that do not change any more, never a view or a field of one.
 */
public interface Still {
    /**
     * @param m has the canvas; 0,0 is the upper left corner of the screen or of the card
     * @param w width of the screen or the card in pixels
     */
    void draw(Material m, int w, int h);
}
