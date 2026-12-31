/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Theme;

import screens.Shots;
import screens.Stage;

/** The home screen, as its real activity shows it. */
final class HomeShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) s.add(Players.number(t) + "-home", () -> home(t, null));
        s.add("home-800", 800, 480, 1, () -> home(Theme.DUSK, null));
        s.add("home-1024", 1024, 600, 1, () -> home(Theme.TEAL, null));
        s.add("home-right", () -> home(Theme.DUSK, HomeKeys.Side.RIGHT));
        s.add("home-scrolls", 800, 480, 1.5f, () -> home(Theme.TEAL, null));
        s.add("home-upright", 600, 1024, 1, () -> home(Theme.GRAPHITE, null));
    }

    private static java.awt.image.BufferedImage home(Theme t, HomeKeys.Side driver) throws Exception {
        Core core = Players.with(t);
        if (driver != null) core.settings().set(HomeKeys.DRIVER_SIDE, driver);
        return Stage.picture(Stage.start(HomeActivity.class, null));
    }
}
