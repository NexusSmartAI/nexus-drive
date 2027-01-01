/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Settings of this package. */
final class HomeKeys {
    /** The side of the driver: the dock stands there in landscape, within easy reach. AUTO: as usual in the country. */
    enum Side { AUTO, LEFT, RIGHT }

    /** What SetUpChain remembers. The first two and SET_UP_RADAR hold the version of the notice about Radar. */
    static final Key<Long> SET_UP_AGREED = Key.number("home.set_up_agreed", 0, 0, 1000);
    static final Key<Long> SET_UP_SKIPPED = Key.number("home.set_up_skipped", 0, 0, 1000);
    /** Radar has saved that it was read. */
    static final Key<Long> SET_UP_RADAR = Key.number("home.set_up_radar", 0, 0, 1000);
    static final Key<Boolean> SET_UP_RUNNING = Key.bool("home.set_up_running", false);
    static final Key<Boolean> SET_UP_HOME_ASKED = Key.bool("home.set_up_home_asked", false);
    static final Key<List<String>> SET_UP_ASKED = Key.list("home.set_up_asked", Collections.emptyList(), 20);
    static final Key<Long> SET_UP_OFFERS = Key.number("home.set_up_offers", 0, 0, 1000);
    static final Key<Side> DRIVER_SIDE = Key.choice("home.driver_side", Side.AUTO);

    /** Component names. Used only after the user has edited the dock; before that home suggests apps. */
    static final Key<List<String>> DOCK = Key.list("home.dock", Collections.emptyList(), Favourites.MAX);
    static final Key<Boolean> DOCK_EDITED = Key.bool("home.dock_edited", false);
    /** What DockMemory keeps. */
    static final Key<List<String>> DOCK_SEEN = Key.list("home.dock_seen", Collections.emptyList(), Favourites.MAX);
    static final Key<List<String>> PHONE_SEEN = Key.list("home.phone_seen", Collections.emptyList(), 1);
    static final Key<List<String>> HIDDEN = Key.list("home.hidden", Collections.emptyList(), 100);

    /** The pages that the user has chosen; see PageMemory. */
    static final Key<String> PAGE = Key.text("home.page", "", 20);
    static final Key<Long> PAGE_BOOT = Key.number("home.page_boot", -1, -1, Integer.MAX_VALUE);
    static final Key<Long> PAGE_SLEPT = Key.number("home.page_slept", 0, 0, Long.MAX_VALUE);

    /** From versions with movable widgets. Nothing reads them any more. */
    private static final List<Key<?>> OLD = Arrays.asList(Key.text("home.large", "", 20), Key.text("home.order", "", 200),
            Key.bool("home.show_radar", true), Key.text("core.car_name", "", 40),
            // Meant one more card. Now it would take the weather away from somebody who had both.
            Key.bool("home.show_media", false),
            // The welcome page before it did everything with one tap.
            Key.bool("home.first_run_done", false), Key.number("home.set_up_seen", 0, 0, 1000));
    private static final Key<Boolean> MEDIA_FOR_WEATHER = Key.bool("home.media_for_weather", false);

    private HomeKeys() {
    }

    /** Removes what an earlier version has stored and what has no meaning any more. */
    static void forgetOld(Settings settings) {
        for (Key<?> k : OLD) settings.reset(k);
    }

    /** Where people drive on the left, they sit on the right. */
    static boolean driverRight(Side chosen, CoreKeys.Traffic traffic) {
        return chosen == Side.RIGHT || chosen == Side.AUTO && traffic == CoreKeys.Traffic.LEFT;
    }

    /**
     * Whether a widget is on the home screen; Radar always is. Now playing needs notification access and is not wanted by
     * everybody, so it waits until the user switches it on; then it takes the place of the weather.
     */
    static Key<Boolean> shown(String widgetId) {
        return WidgetSpec.MEDIA.equals(widgetId) ? MEDIA_FOR_WEATHER : Key.bool("home.show_" + widgetId, true);
    }
}
