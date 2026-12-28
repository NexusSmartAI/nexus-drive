/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.Arrays;

/**
 * Reads the content of tiles. The file is treated as hostile: every count, length and offset is checked and
 * limited. Not thread safe; buffers are reused.
 */
final class MapFile {
    static final int MAX_TILE_BYTES = 8 << 20;
    static final int MAX_NODES = 1 << 17;
    private static final int KEEP_BYTES = 1 << 20;
    private static final int MAX_RINGS = 1 << 14;
    /** How many levels below the base level are put together: 4^4 = 256 stored tiles for one drawn tile. */
    private static final int MAX_LEVELS_DOWN = 4;
    private static final int MARK = 32;

    static final int SKIP = 0;
    static final int SHAPE = 1;
    static final int SHAPE_AND_NAMES = 2;

    /** Receives the content. Arrays are only valid during the call. */
    interface Sink {
        /** A stored tile comes next. water: the file says it is nothing but sea. */
        void tile(int zoom, int x, int y, boolean water);

        /** Returns SKIP, SHAPE or SHAPE_AND_NAMES. */
        int wantsWay(int[] tags, int count);

        /**
         * One line or area. coords holds latitude and longitude in micro degrees in turns; ring i ends before
         * the node ringEnds[i]. The first ring is the outer one.
         */
        void way(int layer, int[] tags, int count, String name, String ref, int[] coords, int[] ringEnds, int rings);

        boolean wantsPoi(int[] tags, int count);

        void poi(int[] tags, int count, String name, int latitude, int longitude);
    }

    final MapHeader header;
    private final Bytes file;
    private final byte[] poiExtra;
    private final byte[] wayExtra;
    private final ByteCursor in = new ByteCursor();
    private final byte[] entry = new byte[2 * MapHeader.INDEX_ENTRY];
    private final int[] tags = new int[15];
    private byte[] raw = new byte[64 * 1024];
    private int[] coords = new int[2048];
    private int[] ringEnds = new int[16];
    private int coordCount;

    // The last stored tile stays in memory, because several drawn tiles are often made from it.
    private MapHeader.Interval rawInterval;
    private int rawX;
    private int rawY;
    private int rawLength;
    private boolean rawWater;

    MapFile(Bytes file) throws IOException {
        this.file = file;
        this.header = MapHeader.read(file);
        poiExtra = extras(header.poiTags);
        wayExtra = extras(header.wayTags);
    }

    /**
     * Gives everything of one drawn tile to the sink.
     *
     * @return false when the file has no data for this place or zoom level
     */
    boolean read(int zoom, int x, int y, Sink sink) throws IOException {
        int dataZoom = Math.min(zoom, header.maxZoom);
        MapHeader.Interval v = header.interval(dataZoom);
        if (v == null) return false;
        int up = zoom - v.baseZoom;
        if (up >= 0) {
            return stored(v, x >> up, y >> up, dataZoom, part(up, x, y), sink);
        }
        if (-up > MAX_LEVELS_DOWN) return false;
        boolean any = false;
        int side = 1 << -up;
        for (int row = 0; row < side; row++) {
            for (int column = 0; column < side; column++) {
                any |= stored(v, x * side + column, y * side + row, dataZoom, 0xFFFF, sink);
            }
        }
        return any;
    }

    /** Frees large buffers. */
    void trim() {
        raw = new byte[0];
        rawInterval = null;
        coords = new int[2048];
    }

    /** Which of the 4x4 parts of a stored tile are covered by a drawn tile; the first part is the top bit. */
    static int part(int up, int x, int y) {
        if (up == 0) return 0xFFFF;
        if (up == 1) return 0xCC00 >>> ((x & 1) * 2 + (y & 1) * 8);
        int column = x >> (up - 2) & 3;
        int row = y >> (up - 2) & 3;
        return 0x8000 >>> (row * 4 + column);
    }

    private boolean stored(MapHeader.Interval v, int x, int y, int zoom, int parts, Sink sink) throws IOException {
        if (x < v.left || y < v.top || x >= v.left + v.columns || y >= v.top + v.rows) return false;
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
        load(v, x, y);
        sink.tile(v.baseZoom, x, y, rawWater);
        if (rawLength > 0) content(v, x, y, zoom, parts, sink);
        if (raw.length > KEEP_BYTES) trim();
        return true;
    }

    private void load(MapHeader.Interval v, int x, int y) throws IOException {
        if (rawInterval == v && rawX == x && rawY == y) return;
        rawInterval = null;
        long number = (long) (y - v.top) * v.columns + (x - v.left);
        boolean last = number == (long) v.columns * v.rows - 1;
        long at = v.start + (header.debug ? MapHeader.INDEX_MARK : 0) + number * MapHeader.INDEX_ENTRY;
        file.read(at, entry, 0, last ? MapHeader.INDEX_ENTRY : entry.length);
        long offset = offset(0);
        long next = last ? v.size : offset(MapHeader.INDEX_ENTRY);
        if (offset < v.indexEnd || next < offset || next > v.size) throw new MapFormatException("bad_index");
        if (next - offset > MAX_TILE_BYTES) throw new MapFormatException("tile_too_large");
        int length = (int) (next - offset);
        if (raw.length < length) raw = new byte[Math.max(length, 64 * 1024)];
        file.read(v.start + offset, raw, 0, length);
        rawWater = (entry[0] & 0x80) != 0;
        rawLength = length;
        rawX = x;
        rawY = y;
        rawInterval = v;
    }

    private long offset(int at) {
        long value = entry[at] & 0x7F;
        for (int i = 1; i < MapHeader.INDEX_ENTRY; i++) value = value << 8 | entry[at + i] & 0xFF;
        return value;
    }

    private void content(MapHeader.Interval v, int x, int y, int zoom, int parts, Sink sink) throws IOException {
        int side = 1 << v.baseZoom;
        int latitude = (int) (Mercator.latitude((double) y / side) * 1e6);
        int longitude = (int) (Mercator.longitude((double) x / side) * 1e6);
        in.reset(raw, 0, rawLength);
        if (header.debug) in.skip(MARK);
        long pois = 0;
        long ways = 0;
        for (int z = v.minZoom; z <= v.maxZoom; z++) {
            int p = in.vbeU();
            int w = in.vbeU();
            if (z <= zoom) {
                pois += p;
                ways += w;
            }
        }
        int skip = in.vbeU();
        if (skip > in.left()) throw new MapFormatException("bad_length");
        int firstWay = in.position() + skip;
        // An entry needs at least 3 bytes, so a count that cannot fit is found before any work is done.
        if (pois > skip || ways > rawLength - firstWay) throw new MapFormatException("bad_count");
        in.limit(firstWay);
        for (long i = 0; i < pois; i++) poi(latitude, longitude, sink);
        in.limit(rawLength);
        in.seek(firstWay);
        for (long i = 0; i < ways; i++) {
            if ((i & 255) == 255 && Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            way(latitude, longitude, parts, sink);
        }
    }

    private void poi(int latitude, int longitude, Sink sink) throws MapFormatException {
        if (header.debug) in.skip(MARK);
        int lat = latitude(latitude + (long) in.vbeS());
        int lon = longitude(longitude + (long) in.vbeS());
        int count = in.u8() & 15;
        tags(count, poiExtra);
        boolean wanted = sink.wantsPoi(tags, count);
        int flags = in.u8();
        String name = null;
        if ((flags & 0x80) != 0) {
            if (wanted) name = in.text(in.left());
            else in.skipText();
        }
        if ((flags & 0x40) != 0) in.skipText();
        if ((flags & 0x20) != 0) in.vbeS();
        if (wanted) sink.poi(tags, count, name, lat, lon);
    }

    private void way(int latitude, int longitude, int parts, Sink sink) throws MapFormatException {
        if (header.debug) in.skip(MARK);
        int size = in.vbeU();
        if (size > in.left()) throw new MapFormatException("bad_length");
        int outerEnd = in.end();
        int wayEnd = in.position() + size;
        in.limit(wayEnd);
        if ((in.u16() & parts) != 0) {
            int special = in.u8();
            int count = special & 15;
            tags(count, wayExtra);
            int wish = sink.wantsWay(tags, count);
            if (wish != SKIP) shape(latitude, longitude, (special >>> 4) - 5, count, wish, sink);
        }
        in.limit(outerEnd);
        in.seek(wayEnd);
    }

    private void shape(int latitude, int longitude, int layer, int count, int wish, Sink sink)
            throws MapFormatException {
        int flags = in.u8();
        boolean names = wish == SHAPE_AND_NAMES;
        String name = null;
        String ref = null;
        if ((flags & 0x80) != 0) {
            if (names) name = in.text(in.left());
            else in.skipText();
        }
        if ((flags & 0x40) != 0) in.skipText();
        if ((flags & 0x20) != 0) {
            if (names) ref = in.text(in.left());
            else in.skipText();
        }
        if ((flags & 0x10) != 0) {
            in.vbeS();
            in.vbeS();
        }
        int blocks = (flags & 0x08) != 0 ? in.vbeU() : 1;
        if (blocks > in.left()) throw new MapFormatException("bad_count");
        boolean twice = (flags & 0x04) != 0;
        for (int b = 0; b < blocks; b++) {
            int rings = in.vbeU();
            if (rings == 0 || rings > MAX_RINGS || rings > in.left()) throw new MapFormatException("bad_count");
            if (ringEnds.length < rings) ringEnds = new int[Math.max(rings, ringEnds.length * 2)];
            coordCount = 0;
            for (int r = 0; r < rings; r++) {
                ring(latitude, longitude, twice);
                ringEnds[r] = coordCount / 2;
            }
            sink.way(layer, tags, count, name, ref, coords, ringEnds, rings);
        }
    }

    private void ring(int latitude, int longitude, boolean twice) throws MapFormatException {
        int nodes = in.vbeU();
        // Each node needs at least 2 bytes, so memory never grows beyond a fixed multiple of the data.
        if (nodes == 0 || nodes > in.left() / 2 || nodes > MAX_NODES - coordCount / 2) {
            throw new MapFormatException("bad_count");
        }
        int need = coordCount + nodes * 2;
        if (coords.length < need) coords = Arrays.copyOf(coords, Math.max(need, coords.length * 2));
        long lat = latitude + (long) in.vbeS();
        long lon = longitude + (long) in.vbeS();
        put(lat, lon);
        long stepLat = 0;
        long stepLon = 0;
        for (int i = 1; i < nodes; i++) {
            int a = in.vbeS();
            int b = in.vbeS();
            // Double delta stores the change of the step, single delta the step itself.
            stepLat = twice ? stepLat + a : a;
            stepLon = twice ? stepLon + b : b;
            lat += stepLat;
            lon += stepLon;
            put(lat, lon);
        }
    }

    private void put(long lat, long lon) throws MapFormatException {
        coords[coordCount++] = latitude(lat);
        coords[coordCount++] = longitude(lon);
    }

    private void tags(int count, byte[] extra) throws MapFormatException {
        for (int i = 0; i < count; i++) {
            tags[i] = in.vbeU();
            if (tags[i] >= extra.length) throw new MapFormatException("bad_tags");
        }
        for (int i = 0; i < count; i++) {
            int bytes = extra[tags[i]];
            if (bytes < 0) in.skipText();
            else in.skip(bytes);
        }
    }

    /** From version 5 on a tag such as "height=%f" has its value stored with the object. This gives its size. */
    private byte[] extras(String[] names) {
        byte[] out = new byte[names.length];
        if (header.version < 5) return out;
        for (int i = 0; i < names.length; i++) {
            int at = names[i].indexOf('=');
            switch (names[i].substring(at + 1)) {
                case "%b":
                    out[i] = 1;
                    break;
                case "%h":
                    out[i] = 2;
                    break;
                case "%i":
                case "%f":
                    out[i] = 4;
                    break;
                case "%s":
                    out[i] = -1;
                    break;
                default:
                    break;
            }
        }
        return out;
    }

    private static int latitude(long v) throws MapFormatException {
        if (v < -90000000 || v > 90000000) throw new MapFormatException("bad_position");
        return (int) v;
    }

    /** A little more than the world is accepted, because areas may be drawn past the date line. */
    private static int longitude(long v) throws MapFormatException {
        if (v < -200000000 || v > 200000000) throw new MapFormatException("bad_position");
        return (int) v;
    }
}
