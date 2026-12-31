/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

public class SceneTest {
    private static final int ZOOM = 14;
    private MapEncoder encoder;
    private int x;
    private int y;

    @Before
    public void setUp() {
        encoder = new MapEncoder();
        encoder.wayTags = new String[]{"highway=primary", "natural=water", "natural=sea", "building=yes",
                "bridge=yes", "highway=residential", "natural=nosea"};
        encoder.poiTags = new String[]{"place=town", "amenity=bench"};
        x = encoder.left() + 1;
        y = encoder.top() + 1;
    }

    /** Positions given as x and y in parts of the tile size, as latitude and longitude in micro degrees. */
    private int[] at(double... parts) {
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i += 2) {
            out[i] = (int) Math.round(Mercator.latitude((y + parts[i + 1]) / (1 << ZOOM)) * 1e6);
            out[i + 1] = (int) Math.round(Mercator.longitude((x + parts[i]) / (1 << ZOOM)) * 1e6);
        }
        return out;
    }

    private MapEncoder.Way way(int layer, int tag, int[] ring) {
        MapEncoder.Way w = new MapEncoder.Way();
        w.tags = new int[]{tag};
        w.layer = layer;
        w.blocks = new int[][][]{{ring}};
        encoder.ways.add(w);
        return w;
    }

    private Scene scene(int zoom, int tx, int ty) throws IOException {
        MapFile file = new MapFile(MapEncoder.bytes(encoder.build()));
        Scene s = new Scene(file.header, "en");
        s.begin(zoom, tx, ty, 256);
        file.read(zoom, tx, ty, s);
        s.end();
        return s;
    }

    @Test
    public void projectsToPixels() throws IOException {
        way(0, 0, at(0.25, 0.5, 0.75, 0.5));
        Scene s = scene(ZOOM, x, y);
        assertEquals(1, s.shapes());
        assertEquals(64, s.points[0], 0.3);
        assertEquals(128, s.points[1], 0.3);
        assertEquals(192, s.points[2], 0.3);
        // The same line one level closer, in the lower left tile.
        s = scene(ZOOM + 1, x * 2, y * 2 + 1);
        assertEquals(128, s.points[0], 0.6);
        assertEquals(0, s.points[1], 0.6);
    }

    @Test
    public void sortsForDrawing() throws IOException {
        way(1, 5, at(0, 0, 1, 1)).tags = new int[]{5, 4};
        way(0, 0, at(0, 0, 1, 1));
        way(3, 3, at(0, 0, 1, 0, 1, 1));
        way(0, 1, at(0, 0, 1, 0, 1, 1));
        way(-1, 0, at(0, 0, 1, 1));
        way(0, 5, at(0, 0, 1, 1));
        Scene s = scene(ZOOM, x, y);
        // Buildings come at zoom 15 only, so five shapes are left.
        Kind[] want = {Kind.WATER, Kind.PRIMARY, Kind.MINOR, Kind.PRIMARY, Kind.MINOR};
        assertEquals(want.length, s.shapes());
        for (int i = 0; i < want.length; i++) assertEquals(want[i], Scene.kind(s.order[i]));
        assertTrue(Scene.layer(s.order[4]) > Scene.layer(s.order[3]));
    }

    @Test
    public void linesOutsideAreLeftOutAndCutIntoPieces() throws IOException {
        way(0, 0, at(0.5, 0.5, 3, 0.5, 5, 0.6, 5, 0.8, 0.5, 0.8));
        way(0, 0, at(4, 4, 5, 5));
        Scene s = scene(ZOOM, x, y);
        assertEquals(1, s.shapes());
        assertEquals(2, s.shapeEnds[0]);
        assertEquals(4, s.partEnds[0]);
        assertEquals(8, s.partEnds[1]);
    }

    @Test
    public void nearPointsAreDroppedButEndsStay() throws IOException {
        double[] p = new double[400];
        for (int i = 0; i < 200; i++) {
            p[i * 2] = 0.2 + i * 0.0001;
            p[i * 2 + 1] = 0.5;
        }
        way(0, 0, at(p));
        Scene s = scene(ZOOM, x, y);
        assertTrue(s.partEnds[0] < 40);
        assertEquals(256 * (0.2 + 0.0199), s.points[s.partEnds[0] - 2], 0.4);
    }

    @Test
    public void seaTiles() throws IOException {
        encoder.water = true;
        assertTrue(scene(ZOOM, x, y).onlySea());
        assertTrue(scene(ZOOM + 2, x * 4 + 3, y * 4).onlySea());
        // Seen from further out it is only a part of the tile.
        Scene s = scene(ZOOM - 2, x >> 2, y >> 2);
        assertEquals(1, s.shapes());
        assertFalse(s.onlySea());
    }

    @Test
    public void namesOfRoadsAndPlaces() throws IOException {
        MapEncoder.Way w = way(0, 0, at(0.1, 0.5, 0.2, 0.5, 0.8, 0.5));
        w.name = "Galle Road\rsi\bX\ren\bGalle Rd";
        way(0, 0, at(0.1, 0.6, 0.9, 0.6)).name = w.name;
        for (int i = 0; i < 2; i++) {
            MapEncoder.Poi p = new MapEncoder.Poi();
            p.tags = new int[]{i};
            p.name = i == 0 ? "Dehiwala" : "Bench";
            int[] place = at(0.75, 0.25);
            p.latitude = place[0];
            p.longitude = place[1];
            encoder.pois.add(p);
        }
        Scene s = scene(ZOOM, x, y);
        assertEquals(2, s.labels.size());
        assertEquals("Dehiwala", s.labels.get(0).text);
        assertEquals("Galle Rd", s.labels.get(1).text);
        assertEquals((x + 0.5) / (1 << ZOOM), s.labels.get(1).x, 1e-7);
        assertEquals(0, s.labels.get(1).angle, 0.5);
        // The place belongs to exactly one of the four closer tiles.
        int found = 0;
        for (int i = 0; i < 4; i++) {
            for (Label l : scene(ZOOM + 1, x * 2 + (i & 1), y * 2 + (i >> 1)).labels) {
                if (l.isPlace()) found++;
            }
        }
        assertEquals(1, found);
    }

    @Test
    public void unknownTagsAreIgnored() throws IOException {
        encoder.wayTags = new String[]{"foo=bar"};
        way(0, 0, at(0, 0, 1, 1));
        assertEquals(0, scene(ZOOM, x, y).shapes());
    }

    /** Down to the right in this tile, and it can be read from below however the map is turned. */
    @Test
    public void theNameOfAStreetLiesAlongIt() throws IOException {
        way(0, 0, at(0.1, 0.2, 0.7, 0.8)).name = "Hill Street";
        Label l = scene(ZOOM, x, y).labels.get(0);
        assertEquals(45, l.angle, 0.5);
        assertEquals(45, l.turn(0), 0.5);
        assertEquals("the map is turned to the east", -45, l.turn(90), 0.5);
        for (int bearing = -360; bearing <= 360; bearing += 7) {
            float turn = l.turn(bearing);
            assertTrue(bearing + ": " + turn, turn > -90.01f && turn <= 90.01f);
            assertEquals("still along the street", 0, Math.sin(Math.toRadians(turn - l.angle + bearing)), 1e-4);
        }
        assertEquals("a town lies level", 0, new Label("Town", Kind.TOWN, 0, 0, 30).turn(90), 0);
    }
}
