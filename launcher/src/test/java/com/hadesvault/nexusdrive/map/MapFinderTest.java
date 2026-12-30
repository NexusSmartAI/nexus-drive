/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.hadesvault.nexusdrive.core.Https;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapFinderTest {
    private static final long MB = 1024 * 1024;
    private final Map<String, List<String>> folders = new HashMap<>();
    private final Map<String, Https.Beginning> files = new HashMap<>();
    private final List<String> asked = new ArrayList<>();

    private final MapFinder finder = new MapFinder(new MapFinder.Server() {
        @Override
        public List<String> folder(String path) throws IOException {
            asked.add(path);
            if (!folders.containsKey(path)) throw new IOException("offline");
            return folders.get(path);
        }

        @Override
        public Https.Beginning beginning(String path) {
            asked.add(path);
            return files.get(path);
        }

        @Override
        public void rest() {
        }
    }, 1000 * MB);

    static byte[] beginning(double south, double west, double north, double east) {
        ByteBuffer b = ByteBuffer.allocate(MapBox.BYTES);
        b.put("mapsforge binary OSM".getBytes(StandardCharsets.US_ASCII)).putInt(200).putInt(5).putLong(1).putLong(2);
        b.putInt((int) (south * 1e6)).putInt((int) (west * 1e6)).putInt((int) (north * 1e6)).putInt((int) (east * 1e6));
        return b.array();
    }

    private void file(String path, long mb, double south, double west, double north, double east) {
        files.put(path, new Https.Beginning(beginning(south, west, north, east), mb * MB));
    }

    @Test
    public void aSmallCountryIsOneFile() throws IOException {
        folders.put("asia/", Arrays.asList("india.map", "sri-lanka.map"));
        file("asia/sri-lanka.map", 90, 5.8, 79.4, 9.9, 82);
        PendingMap m = finder.find(CountriesTest.country("Sri Lanka"), 7, 80);
        assertEquals("asia/sri-lanka.map", m.path);
        assertEquals(90 * MB, m.size);
        assertFalse(m.byHand);
        assertEquals("no other country is asked about", Arrays.asList("asia/", "asia/sri-lanka.map"), asked);
    }

    @Test
    public void ofPartsTheOneInWhoseMiddleTheCarIs() throws IOException {
        folders.put("europe/", Arrays.asList("germany/"));
        folders.put("europe/germany/", Arrays.asList("bayern.map", "hessen.map", "berlin.map", "nrw/"));
        folders.put("europe/germany/nrw/", Arrays.asList("koeln.map"));
        file("europe/germany/bayern.map", 500, 47.2, 8.9, 50.6, 13.9);
        file("europe/germany/hessen.map", 200, 49.3, 7.7, 51.7, 10.3);
        file("europe/germany/berlin.map", 60, 52.3, 13, 52.7, 13.8);
        file("europe/germany/nrw/koeln.map", 100, 50.3, 6, 51.3, 8);
        assertEquals("europe/germany/hessen.map", finder.find(CountriesTest.country("Germany"), 50.4, 9.2).path);
        assertEquals("europe/germany/bayern.map", finder.find(CountriesTest.country("Germany"), 48.8, 11.5).path);
        assertEquals("europe/germany/nrw/koeln.map", finder.find(CountriesTest.country("Germany"), 50.9, 6.9).path);
    }

    @Test
    public void aHugeCountryFileGivesWayToAPart() throws IOException {
        folders.put("europe/", Arrays.asList("france.map", "france/"));
        folders.put("europe/france/", Arrays.asList("alsace.map"));
        file("europe/france.map", 3000, 41, -5, 51, 10);
        file("europe/france/alsace.map", 100, 47.4, 6.8, 49.1, 8.3);
        assertEquals("europe/france/alsace.map", finder.find(CountriesTest.country("France"), 48.3, 7.4).path);
        assertEquals("too_large", assertThrows(MapFormatException.class,
                () -> finder.find(CountriesTest.country("France"), 44, 1)).code);
    }

    @Test
    public void otherTroubles() throws IOException {
        folders.put("asia/", Arrays.asList("japan.map"));
        assertEquals("not_offered", assertThrows(MapFormatException.class,
                () -> finder.find(CountriesTest.country("Sri Lanka"), 7, 80)).code);
        files.put("asia/japan.map", new Https.Beginning(new byte[MapBox.BYTES], 5));
        assertEquals("not a map", "not_offered", assertThrows(MapFormatException.class,
                () -> finder.find(CountriesTest.country("Japan"), 35, 139)).code);
        IOException offline = assertThrows(IOException.class,
                () -> finder.find(CountriesTest.country("Fiji"), -18, 178));
        assertFalse("is tried again", offline instanceof MapFormatException);
    }

    @Test
    public void theAreaIsReadFromTheRealHeaderToo() {
        assertNull(MapBox.read(new byte[10]));
        MapBox b = MapBox.read(beginning(1, 2, 3, 4));
        assertTrue(b.holds(2, 3));
        assertFalse(b.holds(2, 4.1));
        assertEquals(0, b.edge(2, 3), 1e-9);
        assertEquals(1, b.edge(1, 3), 1e-9);
    }
}
