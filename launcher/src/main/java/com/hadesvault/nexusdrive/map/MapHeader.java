/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Header of a binary map file, written from the public format description (versions 3 to 5).
 * Everything is checked here, so that the tile reader can trust these values.
 */
final class MapHeader {
    static final String MAGIC = "mapsforge binary OSM";
    private static final int MAX_HEADER = 1 << 20;
    private static final int MAX_TAGS = 8192;
    private static final int MAX_TEXT = 4096;
    private static final int MAX_INTERVALS = 24;
    static final int INDEX_ENTRY = 5;
    static final int INDEX_MARK = 16;

    /** One sub-file: the data for a range of zoom levels, cut into tiles of one base zoom level. */
    static final class Interval {
        int baseZoom;
        int minZoom;
        int maxZoom;
        long start;
        long size;
        int left;
        int top;
        int columns;
        int rows;
        /** Offsets below this one point into the index, which is not allowed. */
        long indexEnd;
    }

    int version;
    long fileSize;
    long created;
    /** Micro degrees. */
    int minLatitude;
    int minLongitude;
    int maxLatitude;
    int maxLongitude;
    boolean debug;
    boolean hasStart;
    int startLatitude;
    int startLongitude;
    String[] poiTags;
    String[] wayTags;
    Interval[] intervals;
    int minZoom;
    int maxZoom;

    private MapHeader() {
    }

    static MapHeader read(Bytes file) throws IOException {
        int fixed = MAGIC.length() + 4;
        if (file.size() < fixed + 46) throw new MapFormatException("not_a_map");
        byte[] first = new byte[fixed];
        file.read(0, first, 0, fixed);
        if (!new String(first, 0, MAGIC.length(), StandardCharsets.US_ASCII).equals(MAGIC)) {
            throw new MapFormatException("not_a_map");
        }
        ByteCursor in = new ByteCursor();
        in.reset(first, MAGIC.length(), fixed);
        int length = in.i32();
        if (length < 46 || length > MAX_HEADER) throw new MapFormatException("bad_header");
        byte[] all = new byte[(int) Math.min(length, file.size() - fixed)];
        file.read(fixed, all, 0, all.length);
        in.reset(all, 0, all.length);
        MapHeader h = new MapHeader();
        h.parse(in, file.size());
        return h;
    }

    private void parse(ByteCursor in, long actualSize) throws MapFormatException {
        version = in.i32();
        if (version < 3 || version > 5) throw new MapFormatException("bad_version");
        fileSize = in.i64();
        if (fileSize != actualSize) throw new MapFormatException("wrong_size");
        created = in.i64();
        minLatitude = in.i32();
        minLongitude = in.i32();
        maxLatitude = in.i32();
        maxLongitude = in.i32();
        if (!latitude(minLatitude) || !latitude(maxLatitude) || !longitude(minLongitude)
                || !longitude(maxLongitude) || minLatitude >= maxLatitude || minLongitude >= maxLongitude) {
            throw new MapFormatException("bad_area");
        }
        in.u16(); // Pixel size of the tiles the file was made for; it does not change the data.
        if (!in.text(MAX_TEXT).equals("Mercator")) throw new MapFormatException("bad_projection");
        int flags = in.u8();
        debug = (flags & 0x80) != 0;
        if ((flags & 0x40) != 0) {
            startLatitude = in.i32();
            startLongitude = in.i32();
            hasStart = latitude(startLatitude) && longitude(startLongitude);
        }
        if ((flags & 0x20) != 0) in.u8();
        if ((flags & 0x10) != 0) in.skipText();
        if ((flags & 0x08) != 0) in.skipText();
        if ((flags & 0x04) != 0) in.skipText();
        poiTags = tags(in);
        wayTags = tags(in);
        intervals(in);
    }

    private static String[] tags(ByteCursor in) throws MapFormatException {
        int n = in.u16();
        if (n > MAX_TAGS || n > in.left()) throw new MapFormatException("bad_tags");
        String[] tags = new String[n];
        for (int i = 0; i < n; i++) tags[i] = in.text(MAX_TEXT);
        return tags;
    }

    private void intervals(ByteCursor in) throws MapFormatException {
        int n = in.u8();
        if (n == 0 || n > MAX_INTERVALS) throw new MapFormatException("bad_zoom");
        intervals = new Interval[n];
        minZoom = Integer.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            Interval v = new Interval();
            v.baseZoom = in.u8();
            v.minZoom = in.u8();
            v.maxZoom = in.u8();
            v.start = in.i64();
            v.size = in.i64();
            if (v.baseZoom > 20 || v.maxZoom > 30 || v.minZoom > v.maxZoom) throw new MapFormatException("bad_zoom");
            if (v.start < MAGIC.length() || v.size < 0 || v.start > fileSize || v.size > fileSize - v.start) {
                throw new MapFormatException("bad_subfile");
            }
            grid(v);
            intervals[i] = v;
            minZoom = Math.min(minZoom, v.minZoom);
            maxZoom = Math.max(maxZoom, v.maxZoom);
        }
    }

    /** The index has one entry for each tile that touches the area of the file. */
    private void grid(Interval v) throws MapFormatException {
        v.left = Mercator.tile(Mercator.x(minLongitude / 1e6), v.baseZoom);
        v.top = Mercator.tile(Mercator.y(maxLatitude / 1e6), v.baseZoom);
        v.columns = Mercator.tile(Mercator.x(maxLongitude / 1e6), v.baseZoom) - v.left + 1;
        v.rows = Mercator.tile(Mercator.y(minLatitude / 1e6), v.baseZoom) - v.top + 1;
        v.indexEnd = (debug ? INDEX_MARK : 0) + (long) v.columns * v.rows * INDEX_ENTRY;
        if (v.indexEnd > v.size) throw new MapFormatException("bad_index");
    }

    /** The sub-file for a zoom level, or null. */
    Interval interval(int zoom) {
        for (Interval v : intervals) {
            if (zoom >= v.minZoom && zoom <= v.maxZoom) return v;
        }
        return null;
    }

    private static boolean latitude(int v) {
        return v >= -90000000 && v <= 90000000;
    }

    private static boolean longitude(int v) {
        return v >= -180000000 && v <= 180000000;
    }
}
