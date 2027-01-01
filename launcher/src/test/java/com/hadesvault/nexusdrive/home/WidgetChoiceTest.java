/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class WidgetChoiceTest {
    private final MemoryStore store = new MemoryStore();
    private final Settings settings = new Settings(store);
    private final List<WidgetSpec> all = Arrays.asList(spec("map"), spec("speed"), spec("weather"), spec("camera"),
            spec("media"), spec("radar"), spec("obd"), spec("phone"));

    private static WidgetSpec spec(String id) {
        return new WidgetSpec(id, 0, 0, () -> null);
    }

    private String now() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<Place, List<WidgetSpec>> e : WidgetChoice.of(settings, all).entrySet()) {
            for (WidgetSpec w : e.getValue()) out.append(w.id).append(' ');
            if (e.getKey() != Place.WEATHER && e.getKey() != Place.BIG && e.getKey() != Place.SIDE) {
                assertEquals(1, e.getValue().size());
                assertEquals(e.getKey().name().toLowerCase(java.util.Locale.ROOT), e.getValue().get(0).id);
            }
        }
        return out.toString().trim();
    }

    /** What the owner sees after the installation, in the order of the drawing. No music. */
    @Test
    public void allCardsButMusicByDefault() {
        assertEquals("weather speed obd radar map camera phone", now());
    }

    /** Radar is the first page of the big place. */
    @Test
    public void radarAndMapShareTheBigPlace() {
        List<WidgetSpec> big = WidgetChoice.of(settings, all).get(Place.BIG);
        assertEquals(2, big.size());
        assertEquals("radar", big.get(0).id);
        settings.set(HomeKeys.shown("map"), false);
        assertEquals(1, WidgetChoice.of(settings, all).get(Place.BIG).size());
    }

    /** The 360 view is the first page of the side tile. The switches are those of the time when each had a tile of its own. */
    @Test
    public void the360ViewAndThePhoneShareTheSideTile() {
        List<WidgetSpec> side = WidgetChoice.of(settings, all).get(Place.SIDE);
        assertEquals(2, side.size());
        assertEquals("camera", side.get(0).id);
        store.put("home.show_camera", "0");
        side = WidgetChoice.of(settings, all).get(Place.SIDE);
        assertEquals(1, side.size());
        assertEquals("phone", side.get(0).id);
        store.put("home.show_phone", "0");
        assertNull(WidgetChoice.of(settings, all).get(Place.SIDE));
    }

    @Test
    public void thePhoneCanBeSwitchedOff() {
        settings.set(HomeKeys.shown("phone"), false);
        assertEquals("weather speed obd radar map camera", now());
    }

    @Test
    public void hiddenWidgetsAreLeftOut() {
        settings.set(HomeKeys.shown("obd"), false);
        settings.set(HomeKeys.shown("map"), false);
        assertEquals("weather speed radar camera phone", now());
    }

    @Test
    public void radarCannotBeSwitchedOff() {
        for (WidgetSpec w : all) settings.set(HomeKeys.shown(w.id), false);
        assertEquals("radar", now());
    }

    @Test
    public void nowPlayingTakesThePlaceOfTheWeather() {
        settings.set(HomeKeys.shown("media"), true);
        assertEquals("media speed obd radar map camera phone", now());
        settings.set(HomeKeys.shown("weather"), false);
        assertEquals("media speed obd radar map camera phone", now());
        settings.set(HomeKeys.shown("media"), false);
        assertEquals("speed obd radar map camera phone", now());
    }

    @Test
    public void nothingRegistered() {
        assertEquals(0, WidgetChoice.of(settings, Collections.emptyList()).size());
    }

    /** In version 0.2.0 both had a card. The music must not take the weather away by itself. */
    @Test
    public void nowPlayingOfTheOldLayoutDoesNotReplaceTheWeather() {
        store.put("home.show_media", "1");
        store.put("home.show_weather", "1");
        assertEquals("weather speed obd radar map camera phone", now());
        settings.set(HomeKeys.shown("media"), true);
        HomeKeys.forgetOld(settings);
        assertEquals("chosen now, so it stays", "media speed obd radar map camera phone", now());
    }

    /** The settings of version 0.2.0 with its free places. */
    @Test
    public void settingsOfTheOldLayoutDoNoHarm() {
        store.put("home.large", "camera");
        store.put("home.order", "gone\nmedia\nspeed");
        store.put("home.show_radar", "0");
        store.put("home.show_media", "1");
        store.put("home.show_weather", "0");
        store.put("core.car_name", "My car");
        store.put("core.theme", "auto");
        store.put("home.first_run_done", "1");
        assertEquals("speed obd radar map camera phone", now());
        HomeKeys.forgetOld(settings);
        for (String gone : new String[]{"home.large", "home.order", "home.show_radar", "home.show_media", "core.car_name",
                "home.first_run_done"}) {
            assertNull(gone, store.get(gone));
        }
        assertEquals("speed obd radar map camera phone", now());
        assertEquals(Theme.GRAPHITE, settings.get(CoreKeys.THEME));
    }
}
