package com.hadesvault.nexusdrive.map;

import android.graphics.Bitmap;

/** A finished tile. Never changed once it is in the cache. */
final class Tile {
    static final Label[] NO_LABELS = new Label[0];

    /** Null when the whole tile has one colour. */
    final Bitmap bitmap;
    final int color;
    final Label[] labels;

    Tile(Bitmap bitmap, int color, Label[] labels) {
        this.bitmap = bitmap;
        this.color = color;
        this.labels = labels;
    }
}
