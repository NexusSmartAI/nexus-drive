/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Theme;

import android.view.ViewGroup;

import screens.Shots;
import screens.Stage;

/** All apps and the first start. */
final class PlaceShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            s.add(Players.number(t) + "-drawer", () -> {
                Players.with(t);
                HomeActivity a = Stage.start(HomeActivity.class, null);
                Stage.picture(a);
                DockView dock = Stage.find(a.getWindow().getDecorView(), DockView.class);
                ((ViewGroup) dock).getChildAt(0).performClick();
                return Stage.picture(a);
            });
            s.add(Players.number(t) + "-welcome", () -> {
                Players.with(t);
                return Stage.picture(Stage.start(FirstRunActivity.class, null));
            });
        }
    }
}
