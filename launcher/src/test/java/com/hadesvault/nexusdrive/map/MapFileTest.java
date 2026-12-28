/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class MapFileTest {
    /** Writes down everything it gets. */
    private static class Log implements MapFile.Sink {
        final List<int[]> rings = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        final List<String> pois = new ArrayList<>();
        final List<Integer> layers = new ArrayList<>();
        int tiles;
        int water;
        int wish = MapFile.SHAPE_AND_NAMES;

        @Override
        public void tile(int zoom, int x, int y, boolean isWater) {
            tiles++;
            if (isWater) water++;
        }

        @Override
        public int wantsWay(int[] tags, int count) {
            return wish;
        }

        @Override
        public void way(int layer, int[] tags, int count, String name, String ref, int[] coords, int[] ends, int n) {
            layers.add(layer);
            names.add(name + "/" + ref);
            int from = 0;
            for (int i = 0; i < n; i++) {
                rings.add(Arrays.copyOfRange(coords, from * 2, ends[i] * 2));
                from = ends[i];
            }
        }

        @Override
        public boolean wantsPoi(int[] tags, int count) {
            return wish != MapFile.SKIP;
        }

        @Override
        public void poi(int[] tags, int count, String name, int latitude, int longitude) {
            pois.add(name + "@" + latitude + "," + longitude);
        }
    }

    private static int[] line(MapEncoder e) {
        int lat = e.tileLatitude();
        int lon = e.tileLongitude();
        return new int[]{lat - 100, lon + 200, lat - 157, lon + 1200, lat - 5000, lon + 900, lat - 5129, lon - 300};
    }

    private static MapEncoder.Way way(int[]... rings) {
        MapEncoder.Way w = new MapEncoder.Way();
        w.blocks = new int[][][]{rings};
        return w;
    }

    private static Log read(MapEncoder e, int zoom, int x, int y) throws IOException {
        Log log = new Log();
        new MapFile(MapEncoder.bytes(e.build())).read(zoom, x, y, log);
        return log;
    }

    private static Log readFilled(MapEncoder e) throws IOException {
        return read(e, e.baseZoom, e.left() + e.column, e.top() + e.row);
    }

    private static String code(byte[] file) {
        try {
            MapHeader.read(MapEncoder.bytes(file));
            return null;
        } catch (MapFormatException e) {
            return e.code;
        } catch (IOException e) {
            return "io";
        }
    }

    @Test
    public void readsHeaderOfAllVersions() throws IOException {
        for (int version = 3; version <= 5; version++) {
            for (int i = 0; i < 4; i++) {
                MapEncoder e = new MapEncoder();
                e.version = version;
                e.debug = (i & 1) != 0;
                e.extras = (i & 2) != 0;
                MapHeader h = MapHeader.read(MapEncoder.bytes(e.build()));
                assertEquals(version, h.version);
                assertEquals(e.extras, h.hasStart);
                assertEquals(12, h.minZoom);
                assertEquals(17, h.maxZoom);
                assertArrayEquals(e.wayTags, h.wayTags);
            }
        }
    }

    @Test
    public void refusesWrongHeaders() {
        assertEquals("not_a_map", code(new byte[0]));
        assertEquals("not_a_map", code(new byte[5000]));
        MapEncoder e = new MapEncoder();
        for (int version : new int[]{0, 2, 6, -1}) {
            e.version = version;
            assertEquals("bad_version", code(e.build()));
        }
        e.version = 5;
        e.projection = "Other";
        assertEquals("bad_projection", code(e.build()));
        e.projection = "Mercator";
        byte[] all = e.build();
        assertEquals("wrong_size", code(Arrays.copyOf(all, all.length - 1)));
        assertEquals("wrong_size", code(Arrays.copyOf(all, all.length + 1)));
        e.maxLatitude = e.minLatitude;
        e.row = 0;
        assertEquals("bad_area", code(e.build()));
    }

    @Test
    public void hugeIndexIsRefused() {
        byte[] file = new MapEncoder().build();
        // The area of the whole world needs an index far larger than the file.
        byte[] world = new MapEncoder.Out().i32(-80_000_000).i32(-180_000_000).i32(80_000_000).i32(180_000_000)
                .toByteArray();
        System.arraycopy(world, 0, file, 44, 16);
        assertEquals("bad_index", code(file));
    }

    @Test
    public void readsBothWayEncodings() throws IOException {
        for (int i = 0; i < 4; i++) {
            MapEncoder e = new MapEncoder();
            e.debug = (i & 1) != 0;
            MapEncoder.Way w = way(line(e));
            w.twice = (i & 2) != 0;
            w.name = "Galle Road";
            w.house = "12a";
            w.ref = "A2";
            w.labelPosition = true;
            w.layer = -2;
            e.ways.add(w);
            Log log = readFilled(e);
            assertArrayEquals(line(e), log.rings.get(0));
            assertEquals(Arrays.asList("Galle Road/A2"), log.names);
            assertEquals(Arrays.asList(-2), log.layers);
        }
    }

    @Test
    public void numbersOfVariableLength() throws IOException {
        // Fixed bytes, so that a fault shared by encoder and reader would be noticed.
        byte[] b = {0x05, (byte) 0x80, 0x01, 0x45, (byte) 0x80, 0x41, (byte) 0xC0, 0x00};
        ByteCursor in = new ByteCursor();
        in.reset(b, 0, b.length);
        assertEquals(5, in.vbeU());
        assertEquals(128, in.vbeU());
        assertEquals(-5, in.vbeS());
        assertEquals(-128, in.vbeS());
        assertEquals(64, in.vbeS());
        assertEquals(0, in.left());
        byte[] endless = {-1, -1, -1, -1, -1, -1, -1};
        in.reset(endless, 0, endless.length);
        try {
            in.vbeU();
            fail();
        } catch (MapFormatException expected) {
            assertEquals("bad_number", expected.code);
        }
    }

    @Test
    public void readsHolesAndSeveralBlocks() throws IOException {
        MapEncoder e = new MapEncoder();
        int[] a = line(e);
        int[] b = Arrays.copyOf(a, 6);
        MapEncoder.Way w = way(a, b);
        w.blocks = new int[][][]{{a, b}, {b}};
        e.ways.add(w);
        e.ways.add(way(a));
        Log log = readFilled(e);
        assertEquals(3, log.names.size());
        assertEquals(4, log.rings.size());
        assertArrayEquals(b, log.rings.get(1));
        assertArrayEquals(b, log.rings.get(2));
        assertArrayEquals(a, log.rings.get(3));
    }

    @Test
    public void readsPlaces() throws IOException {
        MapEncoder e = new MapEncoder();
        e.debug = true;
        for (int i = 0; i < 2; i++) {
            MapEncoder.Poi p = new MapEncoder.Poi();
            p.name = "Colombo " + i;
            p.house = i == 0 ? "7" : null;
            p.elevation = i == 0 ? -12 : null;
            p.latitude = e.tileLatitude() - 300;
            p.longitude = e.tileLongitude() + 500;
            e.pois.add(p);
        }
        e.ways.add(way(line(e)));
        Log log = readFilled(e);
        String at = "@" + (e.tileLatitude() - 300) + "," + (e.tileLongitude() + 500);
        assertEquals(Arrays.asList("Colombo 0" + at, "Colombo 1" + at), log.pois);
        assertEquals(1, log.rings.size());
        assertEquals("null/null", log.names.get(0));
    }

    @Test
    public void skipsWhatIsNotWanted() throws IOException {
        MapEncoder e = new MapEncoder();
        MapEncoder.Way w = way(line(e));
        w.name = "x";
        e.ways.add(w);
        MapEncoder.Poi p = new MapEncoder.Poi();
        p.name = "y";
        p.latitude = e.tileLatitude();
        p.longitude = e.tileLongitude();
        e.pois.add(p);
        Log log = new Log();
        log.wish = MapFile.SKIP;
        assertTrue(new MapFile(MapEncoder.bytes(e.build())).read(14, e.left() + 1, e.top() + 1, log));
        assertTrue(log.rings.isEmpty());
        assertTrue(log.pois.isEmpty());
    }

    @Test
    public void variableTagValuesOfVersion5() throws IOException {
        MapEncoder e = new MapEncoder();
        e.wayTags = new String[]{"a=%b", "b=%h", "c=%i", "d=%f", "e=%s", "highway=primary"};
        MapEncoder.Way w = way(line(e));
        w.tags = new int[]{0, 5, 1, 2, 3, 4};
        w.tagValues = new MapEncoder.Out().u8(1).u16(2).i32(3).i32(4).text("five").toByteArray();
        e.ways.add(w);
        assertArrayEquals(line(e), readFilled(e).rings.get(0));
        // Before version 5 such a tag is plain text without a value.
        e.version = 4;
        w.tagValues = new byte[0];
        assertArrayEquals(line(e), readFilled(e).rings.get(0));
    }

    @Test
    public void zoomLevelsFilterTheContent() throws IOException {
        MapEncoder e = new MapEncoder();
        for (int z : new int[]{12, 14, 17}) {
            MapEncoder.Way w = way(line(e));
            w.zoom = z;
            w.name = "z" + z;
            e.ways.add(w);
        }
        int x = e.left() + 1;
        int y = e.top() + 1;
        assertEquals(Arrays.asList("z12/null"), read(e, 12, x >> 2, y >> 2).names);
        assertEquals(2, read(e, 14, x, y).names.size());
        assertEquals(3, read(e, 17, x << 3, y << 3).names.size());
        // Closer than the file goes: its last level is used.
        assertEquals(3, read(e, 19, x << 5, y << 5).names.size());
        // Further out than the file goes.
        assertFalse(new MapFile(MapEncoder.bytes(e.build())).read(11, x >> 3, y >> 3, new Log()));
    }

    @Test
    public void subTileBitmap() throws IOException {
        MapEncoder e = new MapEncoder();
        MapEncoder.Way w = way(line(e));
        w.bitmap = 0x8000 >> 6; // Second row, third column.
        e.ways.add(w);
        int x = e.left() + 1;
        int y = e.top() + 1;
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 4; column++) {
                int found = read(e, 16, x * 4 + column, y * 4 + row).names.size();
                assertEquals(row == 1 && column == 2 ? 1 : 0, found);
            }
        }
        assertEquals(1, read(e, 15, x * 2 + 1, y * 2).names.size());
        assertEquals(0, read(e, 15, x * 2, y * 2).names.size());
        assertEquals(0, read(e, 15, x * 2 + 1, y * 2 + 1).names.size());
        assertEquals(1, read(e, 17, x * 8 + 5, y * 8 + 3).names.size());
        assertEquals(1, read(e, 14, x, y).names.size());
    }

    @Test
    public void emptyWaterAndOutsideTiles() throws IOException {
        MapEncoder e = new MapEncoder();
        e.water = true;
        assertEquals(1, readFilled(e).water);
        Log empty = read(e, 14, e.left(), e.top());
        assertEquals(1, empty.tiles);
        assertEquals(0, empty.water);
        assertEquals(1, read(e, 14, e.left() + e.columns() - 1, e.top() + e.rows() - 1).tiles);
        assertEquals(0, read(e, 14, e.left() - 1, e.top()).tiles);
        assertEquals(0, read(e, 14, e.left() + e.columns(), e.top()).tiles);
        assertEquals(0, read(e, 14, 0, 0).tiles);
    }

    @Test
    public void tooManyStoredTilesForOneAreNotRead() throws IOException {
        MapEncoder e = new MapEncoder();
        e.minZoom = 0;
        assertFalse(new MapFile(MapEncoder.bytes(e.build())).read(3, 5, 3, new Log()));
    }

    @Test
    public void hostileCountsAreRefused() throws IOException {
        MapEncoder e = new MapEncoder();
        e.ways.add(way(line(e)));
        byte[] good = e.build();
        MapHeader.Interval v = MapHeader.read(MapEncoder.bytes(good)).intervals[0];
        int tile = (int) (v.start + v.indexEnd);
        // Six levels with two counts and the length of the places take 13 bytes; then the way begins.
        int way = tile + 13;
        assertBroken(good, e, tile + 5, 0x7F); // number of ways
        assertBroken(good, e, way, 0x7F);      // length of the way
        assertBroken(good, e, way + 4, 9);     // tag number
        assertBroken(good, e, way + 6, 0x7F);  // number of rings
        assertBroken(good, e, way + 7, 0x7F);  // number of nodes
        assertBroken(good, e, way + 7, 0);
    }

    private static void assertBroken(byte[] good, MapEncoder e, int at, int value) throws IOException {
        byte[] file = good.clone();
        file[at] = (byte) value;
        try {
            new MapFile(MapEncoder.bytes(file)).read(14, e.left() + 1, e.top() + 1, new Log());
            fail("accepted");
        } catch (MapFormatException expected) {
            // Good.
        }
    }

    private static MapEncoder rich(boolean debug) {
        MapEncoder e = new MapEncoder();
        e.debug = debug;
        e.extras = true;
        e.wayTags = new String[]{"highway=primary", "natural=water", "building=yes", "x=%s"};
        for (int i = 0; i < 6; i++) {
            MapEncoder.Way w = way(line(e), line(e));
            w.tags = new int[]{i % 3, 3};
            w.tagValues = new MapEncoder.Out().text("v").toByteArray();
            w.twice = i % 2 == 0;
            w.name = "n" + i;
            w.zoom = 12 + i;
            if (i == 3) w.blocks = new int[][][]{{line(e)}, {line(e)}};
            e.ways.add(w);
            MapEncoder.Poi p = new MapEncoder.Poi();
            p.name = "p" + i;
            p.latitude = e.tileLatitude() - 40 * i;
            p.longitude = e.tileLongitude() + 90 * i;
            e.pois.add(p);
        }
        return e;
    }

    /** Whatever is damaged: an IOException or a result, but no other exception and no endless work. */
    @Test(timeout = 60000)
    public void damagedFilesNeverCrash() {
        Random random = new Random(20170412);
        int opened = 0;
        int drawn = 0;
        for (int round = 0; round < 40000; round++) {
            MapEncoder e = rich(round % 2 == 0);
            byte[] file = e.build();
            int changes = 1 + random.nextInt(4);
            // Half of the rounds leave the header alone, so that the tiles get their share.
            int from = round % 4 < 2 ? 0 : file.length - 300;
            for (int i = 0; i < changes; i++) {
                file[from + random.nextInt(file.length - from)] = (byte) random.nextInt(256);
            }
            try {
                MapFile map = new MapFile(MapEncoder.bytes(file));
                opened++;
                Scene scene = new Scene(map.header, "en");
                for (int z = 12; z <= 18; z += 2) {
                    int x = z < 14 ? e.left() + 1 >> 14 - z : e.left() + 1 << z - 14;
                    int y = z < 14 ? e.top() + 1 >> 14 - z : e.top() + 1 << z - 14;
                    scene.begin(z, x, y, 256);
                    map.read(z, x, y, scene);
                    scene.end();
                    drawn++;
                }
            } catch (IOException expected) {
                // Good.
            }
        }
        assertTrue(opened > 10000);
        assertTrue(drawn > 10000);
    }

    @Test
    public void everyTruncationIsRefused() {
        byte[] file = rich(true).build();
        for (int n = 0; n < file.length; n++) {
            byte[] cut = Arrays.copyOf(file, n);
            assertNotNull(code(cut));
            if (n < 60) continue;
            // Also when the size in the header fits.
            byte[] size = new MapEncoder.Out().i64(n).toByteArray();
            System.arraycopy(size, 0, cut, 28, 8);
            assertNotNull("length " + n, code(cut));
        }
        assertNull(code(file));
    }

    @Test
    public void aReadFaultPassesAndCanBeTriedAgain() throws IOException {
        MapEncoder e = rich(false);
        Bytes good = MapEncoder.bytes(e.build());
        boolean[] gone = new boolean[1];
        MapFile map = new MapFile(new Bytes() {
            @Override
            public long size() {
                return good.size();
            }

            @Override
            public void read(long at, byte[] to, int from, int count) throws IOException {
                if (gone[0]) throw new IOException("card removed");
                good.read(at, to, from, count);
            }
        });
        gone[0] = true;
        try {
            map.read(14, e.left() + 1, e.top() + 1, new Log());
            fail();
        } catch (IOException expected) {
            gone[0] = false;
        }
        Log log = new Log();
        assertTrue(map.read(14, e.left() + 1, e.top() + 1, log));
        assertFalse(log.names.isEmpty());
    }
}
