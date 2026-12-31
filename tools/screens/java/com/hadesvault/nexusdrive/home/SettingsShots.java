/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Theme;

import screens.Shots;
import screens.Stage;

/** The settings. */
final class SettingsShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            s.add(Players.number(t) + "-settings", () -> {
                Players.with(t);
                return Stage.picture(Stage.start(SettingsActivity.class, null));
            });
        }
    }
}
