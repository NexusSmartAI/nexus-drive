/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Which widgets are on the home screen, in which order, and which one is large. */
final class WidgetChoice {
    /** Null when no widget is large. */
    final WidgetSpec large;
    final List<WidgetSpec> small;

    private WidgetChoice(WidgetSpec large, List<WidgetSpec> small) {
        this.large = large;
        this.small = small;
    }

    static WidgetChoice of(Settings settings, Collection<WidgetSpec> registered) {
        String wanted = settings.get(HomeKeys.LARGE);
        WidgetSpec large = null;
        List<WidgetSpec> small = new ArrayList<>();
        for (WidgetSpec w : ordered(settings, registered)) {
            if (!settings.get(HomeKeys.shown(w.id))) continue;
            if (w.canBeLarge && w.id.equals(wanted)) large = w;
            else small.add(w);
        }
        return new WidgetChoice(large, small);
    }

    /** All registered widgets in the user's order; ones that are missing in the saved order come last. */
    static List<WidgetSpec> ordered(Settings settings, Collection<WidgetSpec> registered) {
        Map<String, WidgetSpec> byId = new LinkedHashMap<>();
        for (WidgetSpec w : registered) byId.put(w.id, w);
        Set<String> ids = new LinkedHashSet<>(settings.get(HomeKeys.ORDER));
        ids.addAll(byId.keySet());
        List<WidgetSpec> out = new ArrayList<>();
        for (String id : ids) {
            WidgetSpec w = byId.get(id);
            if (w != null) out.add(w);
        }
        return out;
    }
}
