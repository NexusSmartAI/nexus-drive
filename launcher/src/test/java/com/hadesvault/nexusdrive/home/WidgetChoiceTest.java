/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class WidgetChoiceTest {
    private final Settings settings = new Settings(new MemoryStore());
    private final List<WidgetSpec> all = Arrays.asList(spec("map", true), spec("speed", true), spec("weather", true),
            spec("camera", true), spec("media", false), spec("obd", true));

    private static WidgetSpec spec(String id, boolean canBeLarge) {
        return new WidgetSpec(id, 0, 0, canBeLarge, () -> null);
    }

    private WidgetChoice now() {
        return WidgetChoice.of(settings, all);
    }

    private static String ids(List<WidgetSpec> list) {
        List<String> out = new ArrayList<>();
        for (WidgetSpec w : list) out.add(w.id);
        return String.join(" ", out);
    }

    @Test
    public void defaultIsALargeMapAndSpeedFirst() {
        assertEquals("map", now().large.id);
        assertEquals("speed obd weather camera", ids(now().small));
    }

    @Test
    public void hiddenWidgetsAreLeftOut() {
        settings.set(HomeKeys.shown("obd"), false);
        settings.set(HomeKeys.shown("map"), false);
        assertNull(now().large);
        assertEquals("speed weather camera", ids(now().small));
    }

    @Test
    public void aWidgetThatCannotBeLargeStaysSmall() {
        settings.set(HomeKeys.shown("media"), true);
        settings.set(HomeKeys.LARGE, "media");
        assertNull(now().large);
        assertEquals("speed obd weather camera media map", ids(now().small));
    }

    @Test
    public void unknownAndMissingIdsInTheOrder() {
        settings.set(HomeKeys.ORDER, Arrays.asList("gone", "media", "media", "speed"));
        settings.set(HomeKeys.shown("media"), true);
        settings.set(HomeKeys.LARGE, "");
        assertEquals("media speed map weather camera obd", ids(now().small));
    }

    @Test
    public void nothingRegistered() {
        WidgetChoice c = WidgetChoice.of(settings, Collections.emptyList());
        assertNull(c.large);
        assertEquals(0, c.small.size());
    }

    /** What the owner sees after the installation: one large map and five small cards, and no music. */
    @Test
    public void sixCardsByDefault() {
        List<WidgetSpec> withRadar = new ArrayList<>(all);
        withRadar.add(spec(WidgetSpec.RADAR, true));
        WidgetChoice c = WidgetChoice.of(settings, withRadar);
        assertEquals("map", c.large.id);
        assertEquals("speed obd weather camera radar", ids(c.small));
        settings.set(HomeKeys.shown(WidgetSpec.MEDIA), true);
        assertEquals("speed obd weather camera radar media", ids(WidgetChoice.of(settings, withRadar).small));
        settings.set(HomeKeys.LARGE, WidgetSpec.RADAR);
        assertEquals(WidgetSpec.RADAR, WidgetChoice.of(settings, withRadar).large.id);
    }
}
