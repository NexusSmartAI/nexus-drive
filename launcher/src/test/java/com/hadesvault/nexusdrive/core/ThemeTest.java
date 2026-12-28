/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;

public class ThemeTest {
    private static long at(String utc) {
        return Instant.parse(utc).toEpochMilli();
    }

    @Test
    public void everyTextColourIsReadable() {
        for (Palette.Accent a : Palette.Accent.values()) {
            for (boolean night : new boolean[] {false, true}) {
                Palette p = Palette.of(night, a);
                for (int back : new int[] {p.background, p.surface, p.raised}) {
                    for (int text : new int[] {p.text, p.textDim, p.accent, p.good, p.warning, p.danger}) {
                        String what = a + " night=" + night + " " + Integer.toHexString(text) + " on "
                                + Integer.toHexString(back);
                        assertTrue(what, Palette.contrast(text, back) >= 4.5);
                    }
                }
                assertTrue(a + " onAccent", Palette.contrast(p.onAccent, p.accent) >= 4.5);
            }
        }
        assertEquals(21, Palette.contrast(0xFF000000, 0xFFFFFFFF), 0.01);
    }

    @Test
    public void sunInColombo() {
        // Colombo at the equinox: sunrise about 00:45 UTC, sunset about 12:52 UTC.
        assertTrue(SunClock.isNight(6.93, 79.85, at("2024-03-20T00:35:00Z")));
        assertFalse(SunClock.isNight(6.93, 79.85, at("2024-03-20T00:55:00Z")));
        assertFalse(SunClock.isNight(6.93, 79.85, at("2024-03-20T12:42:00Z")));
        assertTrue(SunClock.isNight(6.93, 79.85, at("2024-03-20T13:02:00Z")));
    }

    @Test
    public void polarSummerHasNoNight() {
        assertFalse(SunClock.isNight(70, 25, at("2024-06-21T00:00:00Z")));
        assertTrue(SunClock.isNight(70, 25, at("2024-12-21T11:00:00Z")));
    }

    @Test
    public void gpsTimeCorrectsAWrongClock() {
        long[] clock = {at("2026-03-20T18:00:00Z")};
        long[] elapsed = {500_000};
        ThemeControl theme = new ThemeControl(new Settings(new MemoryStore()), () -> clock[0], () -> elapsed[0]);
        theme.setPosition(6.93, 79.85, 0, elapsed[0]);
        assertTrue("without GPS time the clock counts", theme.palette().night);
        theme.setPosition(6.93, 79.85, at("2006-08-04T06:00:00Z"), elapsed[0]);
        assertTrue("a date from long ago is not believed", theme.palette().night);
        theme.setPosition(6.93, 79.85, at("2026-03-20T06:00:00Z"), elapsed[0] - 1000);
        assertFalse(theme.palette().night);
        clock[0] = at("2026-03-20T06:00:01Z");
        theme.refresh();
        assertFalse("setting the clock changes nothing", theme.palette().night);
        elapsed[0] += 12 * 3600_000L;
        theme.refresh();
        assertTrue("the time goes on without new fixes", theme.palette().night);
    }

    @Test
    public void autoFollowsTheSunAndTellsListenersOnce() {
        long[] now = {at("2024-03-20T06:00:00Z")};
        Settings settings = new Settings(new MemoryStore());
        ThemeControl theme = new ThemeControl(settings, () -> now[0], () -> 0);
        theme.setPosition(6.93, 79.85, 0, 0);
        assertFalse(theme.palette().night);
        int[] calls = {0};
        theme.listen(() -> calls[0]++);
        now[0] = at("2024-03-20T18:00:00Z");
        theme.refresh();
        theme.refresh();
        assertTrue(theme.palette().night);
        assertEquals(1, calls[0]);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.DAY);
        assertFalse(theme.palette().night);
        settings.set(CoreKeys.ACCENT, Palette.Accent.GREEN);
        assertEquals(Palette.Accent.GREEN.day, theme.palette().accent);
        assertEquals(3, calls[0]);
    }
}
