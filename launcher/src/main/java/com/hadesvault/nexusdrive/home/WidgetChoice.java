/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Which widgets stand at which place of the home screen: one, and in the big place and in the side tile two as pages.
 * The switches belong to the widgets and not to the places, so they outlive a new layout. Radar is always there; the
 * others can be switched off.
 */
final class WidgetChoice {
    private WidgetChoice() {
    }

    /** In the order of the places. Those without a widget are left out. */
    static Map<Place, List<WidgetSpec>> of(Settings settings, Collection<WidgetSpec> registered) {
        Map<Place, List<WidgetSpec>> out = new EnumMap<>(Place.class);
        for (Place p : Place.values()) {
            List<WidgetSpec> here = new ArrayList<>();
            for (String id : ids(p, settings)) {
                for (WidgetSpec w : registered) {
                    if (w.id.equals(id) && shown(w.id, settings)) here.add(w);
                }
            }
            if (!here.isEmpty()) out.put(p, here);
        }
        return out;
    }

    private static boolean shown(String id, Settings settings) {
        return id.equals(WidgetSpec.RADAR) || settings.get(HomeKeys.shown(id));
    }

    private static String[] ids(Place place, Settings settings) {
        switch (place) {
            case WEATHER:
                // Now playing takes this place when it is wanted.
                return new String[]{settings.get(HomeKeys.shown(WidgetSpec.MEDIA)) ? WidgetSpec.MEDIA : WidgetSpec.WEATHER};
            case SPEED:
                return new String[]{WidgetSpec.SPEED};
            case OBD:
                return new String[]{WidgetSpec.OBD};
            case BIG:
                // The first page comes first after each start of the player.
                return new String[]{WidgetSpec.RADAR, WidgetSpec.MAP};
            default:
                return new String[]{WidgetSpec.CAMERA, WidgetSpec.PHONE};
        }
    }
}
