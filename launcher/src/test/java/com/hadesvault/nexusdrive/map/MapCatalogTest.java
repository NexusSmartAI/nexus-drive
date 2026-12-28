/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class MapCatalogTest {
    @Test
    public void foldersComeBeforeFilesAndEverythingElseIsLeftOut() {
        String page = "<a href=\"?C=N;O=D\">Name</a> <a href=\"/maps/\">Parent Directory</a> <a href=\"../\">up</a>"
                + "<a href=\"japan.map\">japan.map</a><a href=\"japan.map\">again</a>"
                + "<a href='india/'>india/</a><A HREF=\"./new-zealand.map\">x</A>"
                + "<a href=\"https://example.org/a.map\">x</a><a href=\"//example.org/b.map\">x</a>"
                + "<a href=\"..%2Fc.map\">x</a><a href=\"a/../d.map\">x</a><a href=\"readme.txt\">x</a>";
        assertEquals(Arrays.asList("india/", "japan.map", "new-zealand.map"), MapCatalog.parse(page));
        assertTrue(MapCatalog.parse("").isEmpty());
        assertTrue(MapCatalog.parse("href=\"").isEmpty());
    }

    @Test
    public void aHugePageGivesALimitedList() {
        StringBuilder page = new StringBuilder();
        for (int i = 0; i < 5000; i++) page.append("<a href=\"r").append(i).append(".map\">x</a>");
        assertEquals(MapCatalog.MAX_ENTRIES, MapCatalog.parse(page.toString()).size());
    }

    @Test
    public void addressesStayOnTheServer() {
        assertEquals(MapCatalog.ROOT, MapCatalog.url(""));
        assertEquals(MapCatalog.ROOT + "europe/", MapCatalog.url("europe/"));
        assertEquals(MapCatalog.ROOT + "europe/germany/berlin.map", MapCatalog.url("europe/germany/berlin.map"));
        for (String bad : new String[]{"../", "/", "a//b.map", "a.map/", "a/b", "a/../b.map", "a?b.map", "a@b/",
                "a/b/c/d/e/f.map"}) {
            assertThrows(bad, IllegalArgumentException.class, () -> MapCatalog.url(bad));
        }
    }

    @Test
    public void theWayBackEndsAtTheTop() {
        assertEquals("europe/", MapCatalog.parent("europe/germany/"));
        assertEquals("", MapCatalog.parent("europe/"));
        assertEquals("", MapCatalog.parent(""));
    }

    @Test
    public void namesAreReadable() {
        assertEquals("New Zealand", MapCatalog.title("asia/new-zealand.map"));
        assertEquals("North America", MapCatalog.title("north-america/"));
        assertEquals("Berlin", MapCatalog.title("europe/germany/berlin.map"));
        assertEquals("", MapCatalog.title(""));
    }
}
