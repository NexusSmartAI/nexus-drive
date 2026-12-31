/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.View360;

import screens.Packages;
import screens.Stage;

/** What most pictures begin with: a player with a 360 app, in one of the themes. */
public final class Players {
    private Players() {
    }

    public static Core with(Theme t) {
        Stage.packages(new Packages().add(View360.COMPONENT.split("/")[0], "360 view"));
        Core core = Core.get(Stage.app());
        core.theme().choose(t);
        return core;
    }

    /** The samples count the themes from one. */
    public static String number(Theme t) {
        return String.valueOf(t.ordinal() + 1);
    }
}
