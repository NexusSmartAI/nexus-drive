/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import static org.junit.Assert.assertSame;

import org.junit.Test;

public class ThemeTest {
    @Test
    public void everyTextColourIsReadableInAllThemes() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            for (int back : grounds(p)) {
                for (int text : new int[] {p.text, p.textDim, p.accentText, p.warning}) readable(theme, text, back, 4.5);
            }
            for (int back : new int[] {p.chosen, p.key0, p.key1}) readable(theme, p.text, back, 4.5);
            // Only on tiles, fields and the ground, not on a chosen key.
            for (int back : new int[] {p.background, p.surface, p.raised, p.well1, p.tile0}) {
                readable(theme, p.good, back, 4.5);
                readable(theme, p.danger, back, 4.5);
            }
            readable(theme, p.strip, p.background, 4.5);
            readable(theme, p.onAccent, p.main1, 4.5);
            // The words of a main key are large and medium weight; they stand in its middle.
            readable(theme, p.onAccent, Palette.mix(p.main0, p.main1, 0.5f), 4.5);
            for (int back : new int[] {p.warn0, p.warn1}) readable(theme, p.onWarn, back, 7);
            for (int back : new int[] {p.danger0, p.danger1}) readable(theme, p.onDanger, back, 4.5);
            for (int back : new int[] {p.mapLand, p.mapBlock}) readable(theme, p.mapLabel, back, 4.5);
        }
        assertEquals(21, Palette.contrast(0xFF000000, 0xFFFFFFFF), 0.01);
    }

    /** Parts of a ring and lines are shapes, so 3:1 is enough. */
    @Test
    public void shapesAreSeenOnWhatTheyLieOn() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            for (int shape : new int[] {p.lit0, p.lit1, p.lens, p.accent, p.edge, p.warn0, p.warn1, p.danger0, p.danger1}) {
                for (int back : new int[] {p.background, p.groove, p.well0, p.surface}) readable(theme, shape, back, 3);
            }
        }
    }

    /** Four arcs around the own car in green would say that all is well, and nothing here knows that. */
    @Test
    public void whatCamerasSeeIsBlueInEachTheme() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            for (int c : new int[] {p.lens, p.beam}) {
                int red = c >> 16 & 255;
                int green = c >> 8 & 255;
                int blue = c & 255;
                assertTrue(theme + " " + Integer.toHexString(c), blue - green >= 30 && green > red);
            }
        }
    }

    /** Blue in a tile belongs to what Radar sees, so rings and bars are lit without a colour. */
    @Test
    public void ringsAndBarsHaveNoColour() {
        for (Theme theme : Theme.values()) {
            Palette p = Palette.of(theme);
            for (int c : new int[] {p.lit0, p.lit1}) {
                int red = c >> 16 & 255;
                int green = c >> 8 & 255;
                int blue = c & 255;
                int most = Math.max(red, Math.max(green, blue));
                assertTrue(theme + " " + Integer.toHexString(c), most - Math.min(red, Math.min(green, blue)) <= 24);
            }
        }
    }

    private static int[] grounds(Palette p) {
        return new int[] {p.background, p.surface, p.raised, p.tile0, p.tile1, p.well0, p.well1,
                p.screen0, p.mapKey1, p.face1};
    }

    private static void readable(Theme theme, int color, int back, double least) {
        String what = theme + " " + Integer.toHexString(color) + " on " + Integer.toHexString(back);
        assertTrue(what + " " + Palette.contrast(color, back), Palette.contrast(color, back) >= least);
    }

    @Test
    public void graphiteUntilTheUserChoosesAnother() {
        MemoryStore store = new MemoryStore();
        Settings settings = new Settings(store);
        ThemeControl control = new ThemeControl(settings);
        assertSame(Palette.of(Theme.GRAPHITE), control.palette());
        int[] calls = {0};
        control.listen(() -> calls[0]++);
        control.choose(Theme.TEAL);
        assertEquals(Theme.TEAL, control.palette().theme);
        assertEquals(1, calls[0]);
        control.choose(Theme.TEAL);
        assertEquals("nothing is painted again without a change", 1, calls[0]);
        assertEquals("kept for the next start", Theme.TEAL, new ThemeControl(new Settings(store)).palette().theme);
        control.choose(Theme.DUSK);
        control.choose(Theme.GRAPHITE);
        assertEquals(Theme.GRAPHITE, control.palette().theme);
        assertEquals(3, calls[0]);
    }

    /** Dark, light, with the headlamps, and with the sun in version 0.2.0: all are gone. */
    @Test
    public void theLooksOfEarlierVersionsReadAsGraphite() {
        for (String old : new String[] {"night", "day", "lamps", "auto", "NIGHT", "", "purple"}) {
            MemoryStore store = new MemoryStore();
            store.put("core.theme", old);
            store.put("core.accent", "teal");
            store.put("core.lamp_a", "2 off");
            ThemeControl control = new ThemeControl(new Settings(store));
            assertEquals(old, Theme.GRAPHITE, control.palette().theme);
            assertEquals("the old accent chooses no theme", "teal", store.get("core.accent"));
            control.choose(Theme.DUSK);
            assertEquals(Theme.DUSK, control.palette().theme);
        }
    }

    @Test
    public void eachThemeHasItsOwnColours() {
        for (Theme a : Theme.values()) {
            assertEquals(a, Palette.of(a).theme);
            assertSame(Palette.of(a), Palette.of(a));
            assertEquals("a landscape in all but Graphite", a != Theme.GRAPHITE, Palette.of(a).land != null);
            for (Theme b : Theme.values()) {
                if (a != b) assertTrue(Palette.of(a).background != Palette.of(b).background);
            }
        }
    }

    @Test
    public void colourSums() {
        assertEquals(0xFF000000, Palette.mix(0xFF000000, 0xFFFFFFFF, 0));
        assertEquals(0xFFFFFFFF, Palette.mix(0xFF000000, 0xFFFFFFFF, 1));
        assertEquals(0xFF804020, Palette.mix(0xFF000000, 0xFFFF8040, 0.5f));
        assertEquals(0x80123456, Palette.alpha(0xFF123456, 0x80));
        assertEquals(0x40123456, Palette.part(0x80123456, 0.5f));
    }

    @Test
    public void aBlurKeepsPlainAreasAndTheBrightness() {
        int[] plain = new int[40 * 30];
        java.util.Arrays.fill(plain, 0xFF203040);
        Blur.soften(plain, 40, 30, 4);
        for (int c : plain) assertEquals(0xFF203040, c);
        int[] edge = new int[60 * 8];
        for (int i = 0; i < edge.length; i++) edge[i] = i % 60 < 30 ? 0xFF000000 : 0xFFFFFFFF;
        Blur.soften(edge, 60, 8, 3.75f);
        assertEquals(0xFF000000, edge[0]);
        assertEquals(0xFFFFFFFF, edge[59]);
        for (int x = 1; x < 60; x++) assertTrue((edge[x] & 0xFF) >= (edge[x - 1] & 0xFF));
        int middle = (edge[29] & 0xFF) + (edge[30] & 0xFF);
        assertTrue("the edge stays where it was: " + middle, Math.abs(middle - 255) < 12);
    }
}
