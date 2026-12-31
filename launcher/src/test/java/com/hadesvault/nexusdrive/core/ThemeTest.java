/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThemeTest {
    @Test
    public void everyTextColourIsReadable() {
        for (boolean night : new boolean[] {false, true}) {
            Palette p = Palette.of(night);
            for (int back : grounds(p)) {
                for (int text : new int[] {p.text, p.textDim, p.accent, p.good, p.warning, p.danger}) {
                    readable(night, text, back, 4.5);
                }
            }
            readable(night, p.onAccent, p.accent, 4.5);
            readable(night, p.onWarnPlate, p.warnPlate, 4.5);
            readable(night, p.onDangerPlate, p.dangerPlate, 4.5);
        }
        assertEquals(21, Palette.contrast(0xFF000000, 0xFFFFFFFF), 0.01);
    }

    /** The line of a warning is a shape, so 3:1 is enough. It lies on the sky, on the ground and beside tiles. */
    @Test
    public void theLineOfAWarningIsSeenEverywhere() {
        for (boolean night : new boolean[] {false, true}) {
            Palette p = Palette.of(night);
            for (int back : new int[] {p.background, p.skyTop, p.skyLow, p.surface}) {
                readable(night, p.warnLine, back, 3);
                readable(night, p.dangerLine, back, 3);
                readable(night, p.speedLight, back, 3);
            }
        }
    }

    private static int[] grounds(Palette p) {
        return new int[] {p.background, p.surface, p.raised, p.chosen, p.skyLow};
    }

    private static void readable(boolean night, int color, int back, double least) {
        String what = "night=" + night + " " + Integer.toHexString(color) + " on " + Integer.toHexString(back);
        assertTrue(what, Palette.contrast(color, back) >= least);
    }

    @Test
    public void darkUntilTheUserChoosesLight() {
        MemoryStore store = new MemoryStore();
        Settings settings = new Settings(store);
        ThemeControl theme = new ThemeControl(settings, new FakeLamps());
        assertTrue(theme.palette().night);
        int[] calls = {0};
        theme.listen(() -> calls[0]++);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.DAY);
        assertFalse(theme.palette().night);
        assertFalse("kept for the next start", new ThemeControl(new Settings(store), new FakeLamps()).palette().night);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.NIGHT);
        assertTrue(theme.palette().night);
        assertEquals(2, calls[0]);
    }

    private static final class FakeLamps implements ThemeControl.Lamps {
        LampWatch.State state = LampWatch.State.UNKNOWN;
        Runnable changed;

        @Override
        public void follow(Runnable changed) {
            this.changed = changed;
        }

        @Override
        public void leave() {
            changed = null;
        }

        @Override
        public LampWatch.State now() {
            return state;
        }

        void tell(LampWatch.State now) {
            state = now;
            changed.run();
        }
    }

    @Test
    public void withTheHeadlampsOnlyWhenTheUserChoosesIt() {
        Settings settings = new Settings(new MemoryStore());
        FakeLamps lamps = new FakeLamps();
        ThemeControl theme = new ThemeControl(settings, lamps);
        assertEquals("nothing is watched", null, lamps.changed);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.LAMPS);
        assertTrue("not known on this player: dark", theme.palette().night);
        assertFalse(theme.lampsKnown());
        lamps.tell(LampWatch.State.OFF);
        assertFalse(theme.palette().night);
        lamps.tell(LampWatch.State.ON);
        assertTrue(theme.palette().night);
        settings.set(CoreKeys.THEME, CoreKeys.ThemeMode.DAY);
        assertEquals(null, lamps.changed);
        assertFalse(theme.palette().night);
    }

    @Test
    public void aLampSignalMustProveItself() {
        LampWatch w = new LampWatch("");
        assertEquals(LampWatch.STEADY_MS, w.see("0", 0));
        assertEquals(0, w.see("0", 5000));
        for (int i = 6; i < 1000; i++) w.see("0", i * 1000L);
        assertEquals("a value that never changes says nothing", LampWatch.State.UNKNOWN, w.now());
        lasts(w, "1", 1_000_000);
        assertEquals(LampWatch.State.UNKNOWN, w.now());
        lasts(w, "0", 1_010_000);
        assertEquals(LampWatch.State.OFF, w.now());
        assertEquals("2 off", w.toString());
        lasts(w, "1", 1_020_000);
        assertEquals(LampWatch.State.ON, w.now());
        lasts(w, "7", 1_030_000);
        assertEquals("not understood", LampWatch.State.UNKNOWN, w.now());
    }

    @Test
    public void aFlashOfTheLampsChangesNothing() {
        LampWatch w = new LampWatch("2 off");
        lasts(w, "0", -10_000);
        for (long t = 0; t < 60_000; t += 3000) {
            assertTrue(w.see("1", t) > 0);
            assertEquals(LampWatch.State.OFF, w.now());
            w.see("0", t + 1500);
        }
        assertEquals("2 off", w.toString());
    }

    @Test
    public void afterTheStartItIsDarkUntilTheValueIsSure() {
        LampWatch night = new LampWatch("2 off");
        assertTrue(night.see("1", 0) > 0);
        assertEquals("no bright screen at night", LampWatch.State.ON, night.now());
        LampWatch day = new LampWatch("2 on");
        day.see("0", 0);
        assertEquals(LampWatch.State.ON, day.now());
        day.see("0", 5000);
        assertEquals(LampWatch.State.OFF, day.now());
        LampWatch same = new LampWatch("2 off");
        assertEquals(LampWatch.STEADY_MS, same.see("0", 0));
        assertEquals("the player may still write the value of the last drive", LampWatch.State.ON, same.now());
        assertTrue(same.see("1", 3000) > 0);
        assertEquals(0, same.see("1", 8000));
        assertEquals("never light in between", LampWatch.State.ON, same.now());
        LampWatch light = new LampWatch("2 off");
        lasts(light, "0", 0);
        assertEquals(LampWatch.State.OFF, light.now());
        assertEquals("the start is no change", "2 off", light.toString());
        LampWatch once = new LampWatch("1 off");
        lasts(once, "0", 0);
        assertEquals("1 off", once.toString());
        assertEquals("0 unknown", new LampWatch("9 maybe").toString());
    }

    private static void lasts(LampWatch w, String value, long from) {
        w.see(value, from);
        w.see(value, from + LampWatch.STEADY_MS);
    }

    /** Version 0.2.0 could follow the sun. */
    @Test
    public void whatEarlierVersionsStored() {
        MemoryStore store = new MemoryStore();
        store.put("core.theme", "auto");
        assertTrue(new ThemeControl(new Settings(store), new FakeLamps()).palette().night);
        store.put("core.theme", "night");
        assertTrue(new ThemeControl(new Settings(store), new FakeLamps()).palette().night);
        store.put("core.theme", "day");
        assertFalse("chosen by hand", new ThemeControl(new Settings(store), new FakeLamps()).palette().night);
    }

    /** Versions up to 0.6 had five accent colours. There is one look now, and nothing stored is lost. */
    @Test
    public void theAccentOfEarlierVersionsChangesNothing() {
        MemoryStore store = new MemoryStore();
        store.put("core.accent", "teal");
        store.put("core.theme", "day");
        ThemeControl theme = new ThemeControl(new Settings(store), new FakeLamps());
        assertEquals(Palette.of(false).accent, theme.palette().accent);
        assertFalse(theme.palette().night);
        assertEquals("teal", store.get("core.accent"));
    }
}
