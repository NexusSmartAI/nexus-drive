/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class MapMathTest {
    private static final double LAT = 6.9271;
    private static final double LON = 79.8612;

    @Test
    public void mercatorKnownValues() {
        assertEquals(0.5, Mercator.x(0), 1e-12);
        assertEquals(0.5, Mercator.y(0), 1e-12);
        assertEquals(0, Mercator.y(Mercator.MAX_LATITUDE), 1e-9);
        assertEquals(1, Mercator.y(-90), 1e-9);
        assertEquals(LAT, Mercator.latitude(Mercator.y(LAT)), 1e-9);
        assertEquals(LON, Mercator.longitude(Mercator.x(LON)), 1e-9);
        // Slippy map formula for Colombo at zoom 10.
        assertEquals(739, Mercator.tile(Mercator.x(LON), 10));
        assertEquals(492, Mercator.tile(Mercator.y(LAT), 10));
        assertEquals(1023, Mercator.tile(1, 10));
        // One degree of longitude on the equator.
        assertEquals(1.0 / 360, 111319.49 * Mercator.unitsPerMetre(0.5), 1e-8);
        assertEquals(2, Mercator.unitsPerMetre(Mercator.y(60)) / Mercator.unitsPerMetre(0.5), 1e-6);
    }

    @Test
    public void tileKeys() {
        long k = TileKey.of(19, 378000, 251000, Theme.TEAL);
        assertEquals(19, TileKey.zoom(k));
        assertEquals(378000, TileKey.x(k));
        assertEquals(251000, TileKey.y(k));
        assertEquals(Theme.TEAL, TileKey.theme(k));
        for (Theme theme : Theme.values()) {
            long far = TileKey.of(22, (1 << 22) - 1, (1 << 22) - 1, theme);
            assertEquals(theme, TileKey.theme(far));
            assertEquals(22, TileKey.zoom(far));
            assertFalse(TileKey.isOnline(far));
        }
        assertEquals(TileKey.of(17, 94500, 62750, Theme.TEAL), TileKey.parent(k, 2));
    }

    private static Fix fix(double lat, double lon, float speed, float bearing, long ms) {
        return new Fix(lat, lon, speed, bearing, 5, ms);
    }

    @Test
    public void cameraFollowsAndComesToRest() {
        MapCamera c = new MapCamera();
        c.setHeadingUp(true);
        c.fix(fix(LAT, LON, 20, 90, 1000));
        assertTrue(c.step(1000));
        assertEquals(Mercator.x(LON), c.x, 1e-9);
        for (long t = 1030; t < 1990; t += 30) c.step(t);
        assertTrue("moves on between fixes", c.x > Mercator.x(LON));
        assertEquals(90, c.bearing, 3);
        c.fix(fix(LAT, LON + 0.0002, 0, Float.NaN, 2000));
        boolean busy = true;
        long t = 2000;
        while (busy && t < 12000) busy = c.step(t += 30);
        assertFalse(busy);
        assertEquals(Mercator.x(LON + 0.0002), c.x, 1e-9);
        assertEquals("keeps the direction when standing", 90, c.bearing, 0.5);
    }

    /** A place that wanders by a metre while the car stands must not keep the map drawing all the time. */
    @Test
    public void cameraRestsBetweenFixesOfAStandingCar() {
        MapCamera c = new MapCamera();
        c.fix(fix(LAT, LON, 0, Float.NaN, 0));
        c.step(0);
        int pictures = 0;
        for (int second = 1; second <= 60; second++) {
            double wander = (second % 2) / 111_200.0;
            c.fix(fix(LAT + wander, LON, 0, Float.NaN, second * 1000));
            long t = second * 1000;
            pictures++;
            while (c.step(t) && t < second * 1000 + 900) {
                t += 100;
                pictures++;
            }
        }
        assertTrue("pictures in a minute: " + pictures, pictures <= 60 * 6);
    }

    @Test
    public void cameraDoesNotRunAwayWithoutFixes() {
        MapCamera c = new MapCamera();
        c.fix(fix(LAT, LON, 30, 0, 0));
        boolean busy = true;
        for (long t = 0; t < 20000; t += 30) busy = c.step(t);
        assertFalse(busy);
        double metres = (Mercator.y(LAT) - c.y) / Mercator.unitsPerMetre(c.y);
        assertEquals(45, metres, 1);
    }

    @Test
    public void cameraJumpsOverLongDistances() {
        MapCamera c = new MapCamera();
        c.fix(fix(LAT, LON, 0, Float.NaN, 0));
        c.step(0);
        c.fix(fix(7.29, 80.63, 0, Float.NaN, 1000));
        c.step(1000);
        assertEquals(Mercator.x(80.63), c.x, 1e-12);
    }

    @Test
    public void panFollowsTheFingerOnATurnedMap() {
        MapCamera c = new MapCamera();
        c.look(0.5, 0.5, 10);
        c.bearing = 90; // East is up, so pulling the map down shows more of the east.
        double world = c.world(256);
        c.pan(0, 100, 256);
        assertEquals(0.5 + 100 / world, c.x, 1e-9);
        assertEquals(0.5, c.y, 1e-9);
        assertFalse(c.following);
        c.recentre();
        assertTrue(c.following);
    }

    @Test
    public void pinchKeepsThePointInPlace() {
        MapCamera c = new MapCamera();
        c.look(0.5, 0.5, 10);
        c.following = false;
        double before = c.x + 80 / c.world(256);
        c.pinch(2, 80, 0, 256);
        assertEquals(11, c.zoom, 1e-9);
        assertEquals(before, c.x + 80 / c.world(256), 1e-12);
        c.pinch(Double.NaN, 1, 1, 256);
        c.pinch(1e9, 0, 0, 256);
        assertEquals(MapCamera.MAX_ZOOM, c.zoom, 0);
        c.zoomBy(-100);
        for (long t = 0; t < 5000; t += 30) c.step(t);
        assertEquals(MapCamera.MIN_ZOOM, c.zoom, 0);
    }

    @Test
    public void shortestTurn() {
        assertEquals(20, MapCamera.difference(350, 10), 1e-9);
        assertEquals(-20, MapCamera.difference(10, 350), 1e-9);
    }

    @Test
    public void planCoversTheScreen() {
        TilePlan p = new TilePlan();
        MapCamera c = new MapCamera();
        c.look(Mercator.x(LON), Mercator.y(LAT), 15.4);
        for (int turn = 0; turn < 360; turn += 15) {
            c.bearing = turn;
            p.compute(c, 800, 480, 400, 316, 256, 60, 5, Theme.GRAPHITE);
            assertEquals(15, p.zoom);
            assertTrue(p.count > 0 && p.count <= 30);
            for (int sx = 0; sx <= 800; sx += 100) {
                for (int sy = 0; sy <= 480; sy += 80) assertTrue(covered(p, c, sx - 400, sy - 316));
            }
        }
    }

    /** Zooming out over a small country without internet must not take the map away, together with the way back. */
    @Test
    public void aSmallCountryStaysAMapWhenZoomedOut() {
        int minZoom = 5;
        // About 2.4 by 4 degrees, invented.
        Cover cover = new Cover(5_900_000, 79_500_000, 9_900_000, 81_900_000, minZoom);
        TilePlan p = new TilePlan();
        MapCamera c = new MapCamera();
        for (double lon : new double[]{79.55, 80.7, 81.85}) {
            for (double lat : new double[]{5.95, 7.9, 9.85}) {
                for (double zoom = 18; zoom >= minZoom - 1; zoom -= 0.5) {
                    c.look(Mercator.x(lon), Mercator.y(lat), zoom);
                    p.compute(c, 540, 487, 270, 321, 256, 60, minZoom, Theme.GRAPHITE);
                    int blank = 0;
                    boolean middleBlank = false;
                    for (int i = 0; i < p.count; i++) {
                        if (cover.of(TileKey.zoom(p.keys[i]), TileKey.x(p.keys[i]), TileKey.y(p.keys[i])) != Cover.NONE) continue;
                        blank++;
                        middleBlank |= i == p.under(c);
                    }
                    assertTrue(p.under(c) >= 0);
                    assertFalse(lon + " " + lat + " " + zoom, TilePlan.nothing(blank, p.count, middleBlank));
                    if (zoom > minZoom - 1) assertFalse(cover.tooFar(zoom, c.x, c.y));
                }
            }
        }
        assertTrue("then only zooming in helps", cover.tooFar(3, Mercator.x(80), Mercator.y(7)));
        assertFalse("another country", cover.tooFar(3, Mercator.x(10), Mercator.y(50)));
        assertTrue(TilePlan.nothing(9, 9, true));
        assertFalse("half of the picture is still a map", TilePlan.nothing(4, 9, true));
    }

    private static boolean covered(TilePlan p, MapCamera c, double dx, double dy) {
        double r = Math.toRadians(c.bearing);
        double world = c.world(256);
        double x = c.x + (dx * Math.cos(r) - dy * Math.sin(r)) / world;
        double y = c.y + (dx * Math.sin(r) + dy * Math.cos(r)) / world;
        long key = TileKey.of(p.zoom, Mercator.tile(x, p.zoom), Mercator.tile(y, p.zoom), Theme.GRAPHITE);
        for (int i = 0; i < p.count; i++) if (p.keys[i] == key) return true;
        return false;
    }

    @Test
    public void planUsesCoarserTilesWhenMemoryIsSmall() {
        TilePlan p = new TilePlan();
        MapCamera c = new MapCamera();
        c.look(0.7, 0.48, 14);
        p.compute(c, 1920, 1080, 960, 540, 256, 12, 0, Theme.GRAPHITE);
        assertTrue(p.zoom < 14);
        assertTrue(p.count > 0 && p.count <= 12);
        p.compute(c, 1920, 1080, 960, 540, 256, 12, 14, Theme.GRAPHITE);
        assertEquals(0, p.count);
        p.compute(c, 0, 0, 0, 0, 256, 12, 0, Theme.GRAPHITE);
        assertEquals(0, p.count);
    }

    @Test
    public void cacheKeepsTheNewest() {
        List<String> dropped = new ArrayList<>();
        TileCache<String> cache = new TileCache<>(30, dropped::add);
        cache.put(1, "a", 10);
        cache.put(2, "b", 10);
        cache.put(3, "c", 10);
        assertEquals("a", cache.get(1));
        cache.put(4, "d", 10);
        assertNull(cache.get(2));
        assertEquals(30, cache.bytes());
        cache.put(4, "e", 10);
        assertEquals("[b, d]", dropped.toString());
        cache.shrink(10);
        assertEquals(1, cache.count());
        assertEquals("e", cache.get(4));
        cache.clear();
        assertEquals(0, cache.bytes());
        assertEquals(5, dropped.size());
        cache.put(9, "z", 10);
        assertEquals("z", cache.get(9));
        cache.remove(9, "newer");
        cache.remove(8, "z");
        assertEquals("z", cache.get(9));
        cache.remove(9, "z");
        assertNull(cache.get(9));
        assertEquals(0, cache.bytes());
    }

    @Test
    public void clipCutsAreas() {
        Clip clip = new Clip();
        float[] big = {-1e7f, -1e7f, 1e7f, -1e7f, 1e7f, 1e7f, -1e7f, 1e7f};
        int n = clip.area(big, 0, 8, -10, 266);
        assertTrue(n >= 8);
        for (int i = 0; i < n; i++) assertTrue(clip.points()[i] >= -12 && clip.points()[i] <= 268);
        assertEquals(0, clip.area(new float[]{300, 0, 400, 0, 400, 50}, 0, 6, -10, 266));
        assertEquals(6, clip.area(new float[]{1, 2, 3, 4, 5, 9}, 0, 6, 0, 256));
    }

    @Test
    public void labelsDoNotOverlap() {
        LabelPlacer p = new LabelPlacer();
        p.begin();
        assertTrue(p.place("A", 0, 0, 10, 10));
        assertFalse(p.place("B", 5, 5, 15, 15));
        assertFalse("same name twice", p.place("A", 50, 50, 60, 60));
        assertTrue(p.place("B", 10, 0, 20, 10));
        p.begin();
        assertTrue(p.place("A", 50, 50, 60, 60));
        for (int i = 0; i < 100; i++) p.place("n" + i, i * 100, 100, i * 100 + 1, 101);
        assertFalse(p.place("last", 0, 0, 1, 1));
    }

    @Test
    public void namesInSeveralLanguages() {
        assertEquals("Colombo", Label.pick("Kolamba\rsi\bKolamba\ren\bColombo", "en"));
        assertEquals("Kolamba", Label.pick("Kolamba\rsi\bX", "en"));
        assertEquals("Plain", Label.pick(" Pl\nain ", "en"));
        assertNull(Label.pick("\r\r\b", "en"));
        assertNull(Label.pick(null, "en"));
        assertEquals(Label.MAX_LENGTH, Label.pick("x".repeat(5000), "en").length());
    }

    @Test
    public void transferRules() {
        long mb = TransferRules.MB;
        assertNull(TransferRules.refuse(138 * mb, 1000 * mb, TransferRules.RESERVE));
        assertEquals("no_space", TransferRules.refuse(138 * mb, 200 * mb, TransferRules.RESERVE));
        assertEquals("no_size", TransferRules.refuse(-1, 1000 * mb, TransferRules.RESERVE));
        assertEquals("too_large", TransferRules.refuse(TransferRules.MAX_BYTES + 1, Long.MAX_VALUE,
                TransferRules.RESERVE));
        assertEquals(50, TransferRules.percent(69 * mb, 138 * mb));
        assertEquals(100, TransferRules.percent(200, 100));
        assertEquals(-1, TransferRules.percent(5, -1));
        assertEquals("139", TransferRules.megabytes(138 * mb + 1));
    }

    @Test
    public void namesAreReadableInAllThemes() {
        for (Theme theme : Theme.values()) {
            MapColors c = MapColors.of(theme);
            assertTrue(Palette.contrast(c.label, c.halo) >= 7);
            assertTrue(Palette.contrast(c.label, c.land) >= 7);
            assertTrue(Palette.contrast(c.label, c.outside) >= 4.5);
            assertTrue(Palette.contrast(c.waterLabel, c.sea) >= 4.5);
            assertTrue(Palette.contrast(c.parkLabel, c.land) >= 4.5);
            assertSame(c, MapColors.of(theme));
        }
    }

    /** Yellow, orange and red are the colours of warnings. */
    @Test
    public void noRoadLooksLikeAWarning() {
        for (Theme theme : Theme.values()) {
            for (Kind kind : new Kind[]{Kind.MOTORWAY, Kind.TRUNK, Kind.PRIMARY, Kind.SECONDARY, Kind.TERTIARY, Kind.MINOR}) {
                int color = MapColors.of(theme).fill(kind);
                assertTrue(theme + " " + kind, (color >> 16 & 0xFF) <= (color & 0xFF));
            }
        }
    }

    @Test
    public void navigationAppsComeFirst() {
        assertTrue(MapSection.looksLikeNavigation("Maps", "com.google.android.apps.maps") > 0);
        assertEquals(0, MapSection.looksLikeNavigation("Radio", "com.example.fm"));
    }

    /** At the level that the car sees, a main street is a band and a side street still a clear one. */
    @Test
    public void streetsStandOutNearTheCar() {
        assertEquals("as on the samples", 7, Kind.MINOR.width(16, 256), 0.5);
        assertEquals(10, Kind.TERTIARY.width(16, 256), 0.5);
        assertEquals(15, Kind.SECONDARY.width(16, 256), 1);
        assertEquals("further out nothing has changed", 1.9, Kind.MINOR.width(14, 256), 0.01);
        assertTrue(Kind.PATH.width(16, 256) < 2);
        for (int z = 8; z <= 18; z++) {
            for (Kind k : new Kind[]{Kind.MINOR, Kind.TERTIARY, Kind.SECONDARY, Kind.PRIMARY, Kind.TRUNK}) {
                assertTrue(k.width(z, 256) <= Kind.values()[k.ordinal() + 1].width(z, 256));
                assertTrue(k.width(z, 256) <= k.width(z + 1, 256));
            }
        }
    }
}
