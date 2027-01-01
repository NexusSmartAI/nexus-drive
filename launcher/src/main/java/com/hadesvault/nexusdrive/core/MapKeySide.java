/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** At which edge of the map its keys are, and how wide the lowest is. The map and the plate of a warning over it must agree, so both ask here. */
public final class MapKeySide {
    /** A map that takes more of the width has no neighbour, so it has no edge that is nearer to the driver. */
    private static final float WIDE = 0.7f;

    private MapKeySide() {
    }

    /** A map of this size in dp has its key for Google Maps with a word, so that it is high above the lower edge. */
    public static boolean wideKey(float width, float height) {
        return width >= 600 && height >= 440;
    }

    /** On the home screen they are at the edge near the driver: with the menu on the right, that is the left one. */
    public static boolean left(int mapLeft, int mapWidth, int screenWidth) {
        return mapWidth <= screenWidth * WIDE && mapLeft + mapWidth / 2 > screenWidth / 2;
    }
}
