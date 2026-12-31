/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SettingsTest {
    private final MemoryStore store = new MemoryStore();
    private final Settings settings = new Settings(store);

    @Test
    public void damagedValuesReadAsDefault() {
        Key<Long> n = Key.number("t.n", 5, 1, 10);
        Key<Boolean> b = Key.bool("t.b", true);
        store.put("t.n", "11");
        store.put("t.b", "maybe");
        store.put("core.theme", "purple");
        assertEquals(5L, (long) settings.get(n));
        assertTrue(settings.get(b));
        assertEquals(CoreKeys.ThemeMode.NIGHT, settings.get(CoreKeys.THEME));
        store.put("t.n", "x");
        assertEquals(5L, (long) settings.get(n));
    }

    @Test
    public void valuesSurviveARoundTrip() {
        Key<Long> n = Key.number("t.n", 5, 1, 10);
        settings.set(n, 99L);
        assertEquals(10L, (long) settings.get(n));
        settings.set(CoreKeys.SPEED_UNIT, Units.Speed.MPH);
        assertEquals(Units.Speed.MPH, settings.get(CoreKeys.SPEED_UNIT));
        Key<String> name = Key.text("t.name", "", 40);
        settings.set(name, "My\ncar");
        assertEquals("Mycar", settings.get(name));
        settings.reset(name);
        assertEquals("", settings.get(name));
    }

    @Test
    public void listsKeepOrderAndLimit() {
        Key<List<String>> k = Key.list("t.l", Arrays.asList("x"), 3);
        assertEquals(Arrays.asList("x"), settings.get(k));
        settings.set(k, Arrays.asList("b", "", "a", "c", "d"));
        assertEquals(Arrays.asList("b", "a", "c"), settings.get(k));
        settings.set(k, Collections.emptyList());
        assertEquals(Collections.emptyList(), settings.get(k));
    }

    @Test
    public void listenersHearRealChangesOnly() {
        int[] calls = {0};
        Cancel c = settings.listen(CoreKeys.THEME, () -> calls[0]++);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.DAY);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.DAY);
        assertEquals(1, calls[0]);
        c.cancel();
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.NIGHT);
        assertEquals(1, calls[0]);
    }

    @Test
    public void keyNamesNeedAnOwner() {
        assertThrows(IllegalArgumentException.class, () -> Key.bool("nodot", true));
    }

    @Test
    public void choiceRowReadsAndSaves() {
        Row row = Row.choice("t", "", CoreKeys.THEME, Arrays.asList(CoreKeys.ThemeMode.values()),
                Arrays.asList("dark", "light", "lamps"));
        assertEquals(0, row.chosen(settings));
        row.choose(settings, 1);
        assertEquals(CoreKeys.ThemeMode.DAY, settings.get(CoreKeys.THEME));
        assertEquals(1, row.chosen(settings));
    }
}
