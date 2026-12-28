/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** Packs zoom, column, row, night flag and online flag of a tile into one number: lookups need no key objects. */
final class TileKey {
    static final int MAX_ZOOM = 22;
    private static final int BITS = 24;
    private static final int MASK = (1 << BITS) - 1;

    private static final long NIGHT = 1L << 60;
    private static final long ONLINE = 1L << 61;

    private TileKey() {
    }

    static long of(int zoom, int x, int y, boolean night) {
        return (night ? NIGHT : 0) | (long) zoom << (2 * BITS) | (long) x << BITS | y;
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

    static boolean night(long key) {
        return (key & NIGHT) != 0;
    }

    /** The tile that covers this one, some levels further out. */
    static long parent(long key, int levels) {
        return of(zoom(key) - levels, x(key) >> levels, y(key) >> levels, false) | key & (NIGHT | ONLINE);
    }

    /** The same place on the online map. It has one picture for day and night. */
    static long online(long key) {
        return key & ~NIGHT | ONLINE;
    }

    static boolean isOnline(long key) {
        return (key & ONLINE) != 0;
    }
}
