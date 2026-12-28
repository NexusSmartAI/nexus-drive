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
        assertEquals(CoreKeys.ThemeMode.AUTO, settings.get(CoreKeys.THEME));
        store.put("t.n", "x");
        assertEquals(5L, (long) settings.get(n));
    }

    @Test
    public void valuesSurviveARoundTrip() {
        Key<Long> n = Key.number("t.n", 5, 1, 10);
        settings.set(n, 99L);
        assertEquals(10L, (long) settings.get(n));
        settings.set(CoreKeys.ACCENT, Palette.Accent.TEAL);
        assertEquals(Palette.Accent.TEAL, settings.get(CoreKeys.ACCENT));
        settings.set(CoreKeys.CAR_NAME, "My\ncar");
        assertEquals("Mycar", settings.get(CoreKeys.CAR_NAME));
        settings.reset(CoreKeys.CAR_NAME);
        assertEquals("", settings.get(CoreKeys.CAR_NAME));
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
                Arrays.asList("a", "d", "n"));
        assertEquals(0, row.chosen(settings));
        row.choose(settings, 2);
        assertEquals(CoreKeys.ThemeMode.NIGHT, settings.get(CoreKeys.THEME));
        assertEquals(2, row.chosen(settings));
    }
}
