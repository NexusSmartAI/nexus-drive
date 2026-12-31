/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.View360;

import java.util.Arrays;

import screens.Packages;
import screens.Stage;

/** What most pictures begin with: a player with a 360 app, in one of the themes. */
public final class Players {
    private Players() {
    }

    public static Core with(Theme t) {
        Stage.packages(new Packages().add(View360.COMPONENT.split("/")[0], "360 view").add("com.zjinnova.zlink", "Phone link"));
        Core core = Core.get(Stage.app());
        core.theme().choose(t);
        Favourites.save(core.settings(), Arrays.asList("com.example.music/com.example.music.Main", "com.example.messages/com.example.messages.Main",
                "com.example.phone/com.example.phone.Main", "com.example.car_data/com.example.car_data.Main"));
        return core;
    }

    /** The samples count the themes from one. */
    public static String number(Theme t) {
        return String.valueOf(t.ordinal() + 1);
    }
}
