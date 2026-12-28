/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Writes small valid map files for tests, straight from the format description. */
final class MapEncoder {
    /** Growing block of bytes with the number formats of the map file. */
    static final class Out extends ByteArrayOutputStream {
        Out raw(byte[] b) {
            write(b, 0, b.length);
            return this;
        }

        Out u8(int v) {
            write(v);
            return this;
        }

        Out u16(int v) {
            return u8(v >> 8).u8(v);
        }

        Out i32(int v) {
            return u16(v >> 16).u16(v);
        }

        Out i64(long v) {
            return i32((int) (v >> 32)).i32((int) v);
        }

        Out offset(long v, boolean water) {
            return u8((int) (v >> 32) & 0x7F | (water ? 0x80 : 0)).i32((int) v);
        }

        Out vbeU(int v) {
            while (v > 0x7F) {
                u8(v & 0x7F | 0x80);
                v >>>= 7;
            }
            return u8(v);
        }

        Out vbeS(int v) {
            int m = Math.abs(v);
            while (m > 0x3F) {
                u8(m & 0x7F | 0x80);
                m >>>= 7;
            }
            return u8(v < 0 ? m | 0x40 : m);
        }

        Out text(String s) {
            byte[] b = s.getBytes(StandardCharsets.UTF_8);
            return vbeU(b.length).raw(b);
        }
    }

    static final class Way {
        int zoom = 14;
        int layer;
        int[] tags = {0};
        byte[] tagValues = new byte[0];
        String name;
        String house;
        String ref;
        boolean labelPosition;
        boolean twice;
        int bitmap = 0xFFFF;
        /** blocks, rings, then latitude and longitude in micro degrees in turns. */
        int[][][] blocks;
    }

    static final class Poi {
        int zoom = 14;
        int[] tags = {0};
        byte[] tagValues = new byte[0];
        String name;
        String house;
        Integer elevation;
        int latitude;
        int longitude;
    }

    int version = 5;
    boolean debug;
    boolean extras;
    String projection = "Mercator";
    String[] poiTags = {"place=town"};
    String[] wayTags = {"highway=primary"};
    int minLatitude = 6_900_000;
    int minLongitude = 79_800_000;
    int maxLatitude = 6_950_000;
    int maxLongitude = 79_900_000;
    int baseZoom = 14;
    int minZoom = 12;
    int maxZoom = 17;
    /** The column and row, counted from the top left, of the tile that gets the content. */
    int column = 1;
    int row = 1;
    boolean water;
    final List<Way> ways = new ArrayList<>();
    final List<Poi> pois = new ArrayList<>();

    int left() {
        return Mercator.tile(Mercator.x(minLongitude / 1e6), baseZoom);
    }

    int top() {
        return Mercator.tile(Mercator.y(maxLatitude / 1e6), baseZoom);
    }

    int columns() {
        return Mercator.tile(Mercator.x(maxLongitude / 1e6), baseZoom) - left() + 1;
    }

    int rows() {
        return Mercator.tile(Mercator.y(minLatitude / 1e6), baseZoom) - top() + 1;
    }

    /** Micro degrees of the top left corner of the filled tile. */
    int tileLatitude() {
        return (int) (Mercator.latitude((double) (top() + row) / (1 << baseZoom)) * 1e6);
    }

    int tileLongitude() {
        return (int) (Mercator.longitude((double) (left() + column) / (1 << baseZoom)) * 1e6);
    }

    byte[] build() {
        byte[] sub = subFile();
        int length = header(0, 0, sub.length).length;
        byte[] head = header(length, length + (long) sub.length, sub.length);
        return new Out().raw(head).raw(sub).toByteArray();
    }

    private byte[] header(int length, long total, int subLength) {
        Out o = new Out().raw(MapHeader.MAGIC.getBytes(StandardCharsets.US_ASCII));
        o.i32(length == 0 ? 0 : length - 24).i32(version).i64(total).i64(1_700_000_000_000L);
        o.i32(minLatitude).i32(minLongitude).i32(maxLatitude).i32(maxLongitude);
        o.u16(256).text(projection).u8((debug ? 0x80 : 0) | (extras ? 0x7C : 0));
        if (extras) o.i32(6_927_000).i32(79_861_000).u8(12).text("en,si").text("test").text("encoder");
        o.u16(poiTags.length);
        for (String t : poiTags) o.text(t);
        o.u16(wayTags.length);
        for (String t : wayTags) o.text(t);
        o.u8(1).u8(baseZoom).u8(minZoom).u8(maxZoom).i64(length).i64(subLength);
        return o.toByteArray();
    }

    private byte[] subFile() {
        byte[] tile = tile();
        int count = columns() * rows();
        int filled = row * columns() + column;
        long at = count * 5L + (debug ? 16 : 0);
        Out o = new Out();
        if (debug) o.raw("+++IndexStart+++".getBytes(StandardCharsets.US_ASCII));
        for (int i = 0; i < count; i++) o.offset(i <= filled ? at : at + tile.length, water && i == filled);
        return o.raw(tile).toByteArray();
    }

    private void mark(Out o, String text) {
        if (debug) o.raw(String.format("%-32s", text).getBytes(StandardCharsets.US_ASCII));
    }

    private byte[] tile() {
        Out o = new Out();
        mark(o, "###TileStart1,1###");
        Out poiBytes = new Out();
        Out wayBytes = new Out();
        for (int z = minZoom; z <= maxZoom; z++) {
            int p = 0;
            int w = 0;
            for (Poi poi : pois) {
                if (poi.zoom != z) continue;
                p++;
                poi(poiBytes, poi);
            }
            for (Way way : ways) {
                if (way.zoom != z) continue;
                w++;
                way(wayBytes, way);
            }
            o.vbeU(p).vbeU(w);
        }
        o.vbeU(poiBytes.size());
        return o.raw(poiBytes.toByteArray()).raw(wayBytes.toByteArray()).toByteArray();
    }

    private void poi(Out o, Poi p) {
        mark(o, "***POIStart1***");
        o.vbeS(p.latitude - tileLatitude()).vbeS(p.longitude - tileLongitude());
        o.u8(5 << 4 | p.tags.length);
        for (int t : p.tags) o.vbeU(t);
        o.raw(p.tagValues);
        o.u8((p.name != null ? 0x80 : 0) | (p.house != null ? 0x40 : 0) | (p.elevation != null ? 0x20 : 0));
        if (p.name != null) o.text(p.name);
        if (p.house != null) o.text(p.house);
        if (p.elevation != null) o.vbeS(p.elevation);
    }

    private void way(Out out, Way w) {
        Out o = new Out();
        o.u16(w.bitmap).u8(w.layer + 5 << 4 | w.tags.length);
        for (int t : w.tags) o.vbeU(t);
        o.raw(w.tagValues);
        o.u8((w.name != null ? 0x80 : 0) | (w.house != null ? 0x40 : 0) | (w.ref != null ? 0x20 : 0)
                | (w.labelPosition ? 0x10 : 0) | (w.blocks.length > 1 ? 0x08 : 0) | (w.twice ? 0x04 : 0));
        if (w.name != null) o.text(w.name);
        if (w.house != null) o.text(w.house);
        if (w.ref != null) o.text(w.ref);
        if (w.labelPosition) o.vbeS(12).vbeS(-7);
        if (w.blocks.length > 1) o.vbeU(w.blocks.length);
        for (int[][] block : w.blocks) {
            o.vbeU(block.length);
            for (int[] ring : block) ring(o, ring, w.twice);
        }
        mark(out, "---WayStart1---");
        out.vbeU(o.size()).raw(o.toByteArray());
    }

    private void ring(Out o, int[] c, boolean twice) {
        o.vbeU(c.length / 2);
        o.vbeS(c[0] - tileLatitude()).vbeS(c[1] - tileLongitude());
        int lastLat = 0;
        int lastLon = 0;
        for (int i = 2; i < c.length; i += 2) {
            int lat = c[i] - c[i - 2];
            int lon = c[i + 1] - c[i - 1];
            o.vbeS(twice ? lat - lastLat : lat).vbeS(twice ? lon - lastLon : lon);
            lastLat = lat;
            lastLon = lon;
        }
    }

    /** A file in memory. */
    static Bytes bytes(byte[] data) {
        return new Bytes() {
            @Override
            public long size() {
                return data.length;
            }

            @Override
            public void read(long at, byte[] to, int from, int count) throws IOException {
                if (at < 0 || count < 0 || at > data.length - count) throw new IOException("outside");
                System.arraycopy(data, (int) at, to, from, count);
            }
        };
    }
}
