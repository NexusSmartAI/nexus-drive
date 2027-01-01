/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DockMemoryTest {
    private final MemoryStore store = new MemoryStore();
    private final Settings settings = new Settings(store);

    private static AppEntry app(String pkg, String label, boolean system) {
        return new AppEntry(pkg + "/" + pkg + ".Main", pkg, label, system);
    }

    @Test
    public void comesBackAsItWas() {
        List<AppEntry> dock = Arrays.asList(app("a.phone", "Phone", true), app("b.music", "Songs | more", false));
        DockMemory.keep(settings, dock, app("c.link", "Link", false));
        List<AppEntry> back = DockMemory.read(settings);
        assertTrue(DockMemory.same(dock, back));
        assertEquals("b.music", back.get(1).packageName);
        assertEquals("c.link", DockMemory.phone(settings).packageName);
        assertFalse("the user has not edited the dock", settings.get(HomeKeys.DOCK_EDITED));
        assertTrue(settings.get(HomeKeys.DOCK).isEmpty());
    }

    @Test
    public void nothingAtFirst() {
        assertTrue(DockMemory.read(settings).isEmpty());
        assertNull(DockMemory.phone(settings));
        DockMemory.keep(settings, new ArrayList<>(), null);
        assertTrue(DockMemory.read(settings).isEmpty());
        assertNull(DockMemory.phone(settings));
    }

    @Test
    public void damagedLinesAreLeftOut() {
        store.values.put("home.dock_seen", "x\n1|\n1|noslash|A\n1|/b|A\n1|a/|A\n|a/b|A\n0|a/b|Good\n10|a/b|C");
        List<AppEntry> back = DockMemory.read(settings);
        assertEquals(1, back.size());
        assertEquals("Good", back.get(0).label);
    }

    @Test
    public void everyDifferenceCounts() {
        List<AppEntry> dock = Arrays.asList(app("a", "A", false), app("b", "B", false));
        assertFalse(DockMemory.same(dock, dock.subList(0, 1)));
        assertFalse(DockMemory.same(dock, Arrays.asList(dock.get(1), dock.get(0))));
        assertFalse(DockMemory.same(dock, Arrays.asList(app("a", "New name", false), dock.get(1))));
        assertFalse(DockMemory.same(dock, Arrays.asList(app("a", "A", true), dock.get(1))));
    }
}
