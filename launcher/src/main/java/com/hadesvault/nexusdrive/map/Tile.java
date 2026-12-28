/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.graphics.Bitmap;

/** A finished tile, drawn from the map file or loaded as a picture. Never changed once it is in the cache. */
final class Tile {
    static final Label[] NO_LABELS = new Label[0];

    /** Null when the whole tile has one colour. */
    final Bitmap bitmap;
    final int color;
    final Label[] labels;
    /** The map file has nothing for this place, although it lies in its area. */
    final boolean hole;
    /** A picture from the online map: the names are in it, and it has no night colours. */
    final boolean online;
    /** Only for the online map: when it was loaded, and until when it counts as new. */
    final long loaded;
    final long due;

    Tile(Bitmap bitmap, int color, Label[] labels) {
        this(bitmap, color, labels, false, false, 0, 0);
    }

    Tile(Bitmap bitmap, long loaded, long due) {
        this(bitmap, 0, NO_LABELS, false, true, loaded, due);
    }

    static Tile hole(int color) {
        return new Tile(null, color, NO_LABELS, true, false, 0, 0);
    }

    private Tile(Bitmap bitmap, int color, Label[] labels, boolean hole, boolean online, long loaded, long due) {
        this.bitmap = bitmap;
        this.color = color;
        this.labels = labels;
        this.hole = hole;
        this.online = online;
        this.loaded = loaded;
        this.due = due;
    }

    boolean old(long now) {
        return online && TileDisk.old(loaded, due, now);
    }
}
