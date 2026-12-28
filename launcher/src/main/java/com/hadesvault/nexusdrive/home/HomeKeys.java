/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Settings of this package. */
final class HomeKeys {
    /** The side of the driver: the dock stands there in landscape, within easy reach. */
    enum Side { LEFT, RIGHT }

    static final Key<Boolean> FIRST_RUN_DONE = Key.bool("home.first_run_done", false);
    static final Key<Side> DRIVER_SIDE = Key.choice("home.driver_side", Side.LEFT);

    /** ID of the widget in the large place, or empty for none. */
    static final Key<String> LARGE = Key.text("home.large", WidgetSpec.MAP, 20);
    static final Key<List<String>> ORDER = Key.list("home.order", Arrays.asList(WidgetSpec.SPEED, WidgetSpec.OBD,
            WidgetSpec.WEATHER, WidgetSpec.CAMERA, WidgetSpec.RADAR, WidgetSpec.MEDIA, WidgetSpec.MAP), 20);

    /** Component names. Used only after the user has edited the dock; before that home suggests apps. */
    static final Key<List<String>> DOCK = Key.list("home.dock", Collections.emptyList(), Favourites.MAX);
    static final Key<Boolean> DOCK_EDITED = Key.bool("home.dock_edited", false);
    static final Key<List<String>> HIDDEN = Key.list("home.hidden", Collections.emptyList(), 100);

    private HomeKeys() {
    }

    /**
     * Whether a widget is on the home screen. Now playing needs notification access and is not wanted by everybody, so
     * it waits until the user switches it on.
     */
    static Key<Boolean> shown(String widgetId) {
        return Key.bool("home.show_" + widgetId, !WidgetSpec.MEDIA.equals(widgetId));
    }
}
