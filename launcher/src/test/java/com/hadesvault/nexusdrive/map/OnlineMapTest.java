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

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/** The disk, the area of a map file, the night look and the button for other apps. */
public class OnlineMapTest {
    private static final long DAY = TileDisk.DAY_MS;
    private static final long NOW = 1_798_000_000_000L;

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static TileDisk.Saved piece(int size, long loaded) {
        byte[] image = new byte[size];
        image[size - 1] = 7;
        return new TileDisk.Saved(image, loaded, TileDisk.due(loaded, 0), "\"mark\"", "");
    }

    private static long key(int x) {
        return TileKey.online(TileKey.of(16, x, 5, Theme.GRAPHITE));
    }

    @Test
    public void whatWasWrittenComesBack() throws IOException {
        TileDisk disk = new TileDisk(new File(folder.getRoot(), "tiles"), 1000_000);
        assertNull(disk.read(key(1)));
        assertEquals(0, disk.bytes());
        disk.write(key(1), piece(500, NOW));
        TileDisk.Saved s = new TileDisk(new File(folder.getRoot(), "tiles"), 1000_000).read(key(1));
        assertArrayEquals(piece(500, NOW).image, s.image);
        assertEquals(NOW, s.loaded);
        assertEquals("\"mark\"", s.etag);
        long size = disk.bytes();
        assertTrue(size > 500);
        disk.write(key(1), piece(500, NOW + 1));
        assertEquals("replaced, not added", size, disk.bytes());
        disk.clear();
        assertEquals(0, disk.bytes());
        assertNull(disk.read(key(1)));
    }

    @Test
    public void theOldestGoFirstWhenTheFolderIsFull() throws IOException {
        File root = folder.newFolder();
        TileDisk disk = new TileDisk(root, 20_000);
        for (int i = 0; i < 30; i++) {
            disk.write(key(i), piece(1000, NOW + i));
            assertTrue(new File(root, "16_" + i + "_5.tile").setLastModified(NOW + i * 10_000L));
            assertTrue(disk.bytes() <= 20_000);
        }
        assertNull(disk.read(key(0)));
        assertNotNull(disk.read(key(29)));
        long real = 0;
        for (File f : root.listFiles()) real += f.length();
        assertEquals(real, disk.bytes());
        assertTrue("not emptied more than needed", real > 15_000);
    }

    @Test
    public void damagedFilesAndLeftoversGo() throws IOException {
        File root = folder.newFolder();
        TileDisk disk = new TileDisk(root, 20_000);
        for (String name : new String[]{"16_1_5.tile", "16_2_5.part"}) {
            try (FileOutputStream out = new FileOutputStream(new File(root, name))) {
                out.write(new byte[]{1, 2, 3, 4, 5, 6});
            }
        }
        assertNull(disk.read(key(1)));
        assertEquals(0, disk.bytes());
        assertEquals(0, root.list().length);
    }

    @Test
    public void keptSevenDaysAtLeastAndLongerWhenTheServerSaysSo() {
        assertEquals(NOW + 7 * DAY, TileDisk.due(NOW, 0));
        assertEquals(NOW + 7 * DAY, TileDisk.due(NOW, 3600_000));
        assertEquals(NOW + 30 * DAY, TileDisk.due(NOW, 30 * DAY));
        assertEquals(NOW + 365 * DAY, TileDisk.due(NOW, 5000 * DAY));
        assertFalse(TileDisk.old(NOW, NOW + 7 * DAY, NOW + 7 * DAY - 1));
        assertTrue(TileDisk.old(NOW, NOW + 7 * DAY, NOW + 7 * DAY));
        assertTrue("the clock was wrong", TileDisk.old(NOW, NOW + 7 * DAY, NOW - 2 * DAY));
    }

    @Test
    public void theFileWinsOnlyWhereItCoversAll() {
        // About the island of Sri Lanka.
        Cover c = new Cover(5_900_000, 79_500_000, 9_900_000, 81_900_000, 5);
        int colomboX = Mercator.tile(Mercator.x(79.86), 14);
        int colomboY = Mercator.tile(Mercator.y(6.93), 14);
        assertEquals(Cover.FULL, c.of(14, colomboX, colomboY));
        assertEquals("the whole island in one tile", Cover.PART,
                c.of(5, Mercator.tile(Mercator.x(80), 5), Mercator.tile(Mercator.y(7), 5)));
        assertEquals("Chennai", Cover.NONE,
                c.of(14, Mercator.tile(Mercator.x(80.27), 14), Mercator.tile(Mercator.y(13.08), 14)));
        assertEquals("below the first level of the file", Cover.NONE, c.of(4, 11, 7));
    }

    private static int dark(int color) {
        float[] m = MapColors.darkPicture();
        float[] in = {color >> 16 & 255, color >> 8 & 255, color & 255, 255};
        int out = 0xFF;
        for (int row = 0; row < 3; row++) {
            float v = m[row * 5 + 4];
            for (int i = 0; i < 4; i++) v += m[row * 5 + i] * in[i];
            out = out << 8 | Math.max(0, Math.min(255, Math.round(v)));
        }
        return out;
    }

    @Test
    public void namesStayReadableAtNight() {
        int land = dark(0xFFF2EFE9);
        assertTrue("dark ground", Palette.contrast(land, 0xFF000000) < 2);
        for (int text : new int[]{0xFF000000, 0xFF222222, 0xFF444444}) {
            assertTrue(Palette.contrast(dark(text), land) >= 4.5);
            assertTrue("on white roads", Palette.contrast(dark(text), dark(0xFFFFFFFF)) >= 4.5);
        }
        int water = dark(0xFFAAD3DF);
        assertTrue("water stays blue", (water & 255) > (water >> 16 & 255));
        assertTrue("water differs from land", Palette.contrast(water, land) > 1.15);
    }

    @Test
    public void thePlaceForGoogleMaps() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            assertEquals("geo:6.92710,79.86120?z=16", Navigation.place(true, 6.9271, 79.8612));
            assertEquals("geo:0,0", Navigation.place(false, 6.9271, 79.8612));
        } finally {
            Locale.setDefault(before);
        }
    }
}
