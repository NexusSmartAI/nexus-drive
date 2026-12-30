/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** The area of a map file, from its first bytes. So a file can be judged before it is loaded. Free of Android. */
final class MapBox {
    /** So much of the beginning of a file is needed. */
    static final int BYTES = 60;
    private static final int AREA_AT = 44;

    /** Millionths of a degree. */
    final int south;
    final int west;
    final int north;
    final int east;

    MapBox(int south, int west, int north, int east) {
        this.south = south;
        this.west = west;
        this.north = north;
        this.east = east;
    }

    /** @return null when this is not the beginning of a map file */
    static MapBox read(byte[] first) {
        if (first.length < BYTES) return null;
        if (!new String(first, 0, 20, StandardCharsets.US_ASCII).equals("mapsforge binary OSM")) return null;
        ByteBuffer in = ByteBuffer.wrap(first);
        MapBox b = new MapBox(in.getInt(AREA_AT), in.getInt(AREA_AT + 4), in.getInt(AREA_AT + 8), in.getInt(AREA_AT + 12));
        return b.south < b.north && b.west < b.east ? b : null;
    }

    boolean holds(double lat, double lon) {
        return lat * 1e6 >= south && lat * 1e6 <= north && lon * 1e6 >= west && lon * 1e6 <= east;
    }

    /**
     * How far from the middle a place is: 0 in the middle, 1 at the edge. The areas of neighbouring regions overlap, and
     * a place belongs most likely to the region in whose middle it is.
     */
    double edge(double lat, double lon) {
        double y = Math.abs(lat * 1e6 - (south / 2.0 + north / 2.0)) / ((north / 2.0 - south / 2.0));
        double x = Math.abs(lon * 1e6 - (west / 2.0 + east / 2.0)) / ((east / 2.0 - west / 2.0));
        return Math.max(x, y);
    }
}
