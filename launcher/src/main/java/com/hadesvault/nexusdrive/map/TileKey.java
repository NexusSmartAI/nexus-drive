/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Theme;

/** Packs zoom, column, row, theme and online flag of a tile into one number: lookups need no key objects. */
final class TileKey {
    static final int MAX_ZOOM = 22;
    private static final int BITS = 24;
    private static final int MASK = (1 << BITS) - 1;

    private static final Theme[] THEMES = Theme.values();
    private static final int THEME_AT = 58;
    private static final long THEME = 3L << THEME_AT;
    private static final long ONLINE = 1L << 61;

    private TileKey() {
    }

    static long of(int zoom, int x, int y, Theme theme) {
        return (long) theme.ordinal() << THEME_AT | (long) zoom << (2 * BITS) | (long) x << BITS | y;
    }

    static int zoom(long key) {
        return (int) (key >>> (2 * BITS)) & 0x1F;
    }

    static int x(long key) {
        return (int) (key >>> BITS) & MASK;
    }

    static int y(long key) {
        return (int) key & MASK;
    }

    /** The colours in which the tile is painted. Of an online tile the answer says nothing. */
    static Theme theme(long key) {
        return THEMES[(int) (key >>> THEME_AT) & 3];
    }

    /** The tile that covers this one, some levels further out. */
    static long parent(long key, int levels) {
        return of(zoom(key) - levels, x(key) >> levels, y(key) >> levels, THEMES[0]) | key & (THEME | ONLINE);
    }

    /** The same place on the online map. It has one picture for all themes. */
    static long online(long key) {
        return key & ~THEME | ONLINE;
    }

    static boolean isOnline(long key) {
        return (key & ONLINE) != 0;
    }
}
