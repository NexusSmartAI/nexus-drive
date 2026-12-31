/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.info.Cards;
import com.hadesvault.nexusdrive.map.MapActivity;
import com.hadesvault.nexusdrive.map.Town;

import com.hadesvault.radar.RadarNeeds;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;

import screens.Packages;
import screens.Shots;
import screens.Stage;

/** The big place, the phone and camera cards in all their states, all apps and the first start. */
final class PlaceShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            String n = Players.number(t);
            s.add(n + "-map", () -> map(t, HomeKeys.Side.LEFT, 9, false));
            s.add(n + "-map-full", () -> {
                Town town = Town.open(Players.with(t));
                MapActivity a = Stage.start(MapActivity.class, null);
                Stage.picture(a);
                town.drive(a.getWindow().getDecorView(), Float.NaN, false);
                return Stage.picture(a);
            });
            s.add(n + "-cards", 1200, 1530, 1, () -> Stage.view(a -> {
                Players.with(t);
                return Cards.all(a, Palette.of(t));
            }));
            s.add(n + "-drawer", () -> drawer(t));
            s.add(n + "-welcome", () -> welcome(t));
        }
        s.add("2-map-1024", 1024, 600, 1, () -> map(Theme.DUSK, HomeKeys.Side.LEFT, 9, false));
        s.add("2-map-800", 800, 480, 1, () -> map(Theme.DUSK, HomeKeys.Side.LEFT, 9, true));
        s.add("2-map-mirrored", () -> map(Theme.DUSK, HomeKeys.Side.RIGHT, 9, false));
        s.add("2-map-800-mirrored", 800, 480, 1, () -> map(Theme.DUSK, HomeKeys.Side.RIGHT, 9, false));
        s.add("2-map-pressed", () -> {
            HomeActivity a = town(Theme.DUSK, HomeKeys.Side.LEFT, 9, false);
            press(a.getWindow().getDecorView());
            return Stage.picture(a);
        });
        s.add("2-drawer-1024", 1024, 600, 1, () -> drawer(Theme.DUSK));
        s.add("2-drawer-800", 800, 480, 1, () -> drawer(Theme.DUSK));
        s.add("2-welcome-1024", 1024, 600, 1, () -> welcome(Theme.DUSK));
        s.add("2-welcome-800", 800, 480, 1, () -> welcome(Theme.DUSK));
    }

    private static BufferedImage map(Theme t, HomeKeys.Side driver, float course, boolean stale) throws Exception {
        return Stage.picture(town(t, driver, course, stale));
    }

    private static HomeActivity town(Theme t, HomeKeys.Side driver, float course, boolean stale) throws Exception {
        Core core = Players.with(t);
        ((Packages) Stage.packages()).add("com.google.android.apps.maps", "Maps").add("com.zjinnova.zlink", "Phone link");
        core.settings().set(HomeKeys.DRIVER_SIDE, driver);
        Town town = Town.open(core);
        HomeActivity a = Stage.start(HomeActivity.class, null);
        Stage.picture(a);
        View all = a.getWindow().getDecorView();
        ((ViewGroup) Stage.find(all, BigPlace.class).getChildAt(0)).getChildAt(1).performClick();
        Stage.picture(a);
        town.drive(all, course, stale);
        return a;
    }

    /** A finger on every key at once. */
    private static void press(View v) {
        if (v.isClickable()) v.setPressed(true);
        if (!(v instanceof ViewGroup)) return;
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) press(((ViewGroup) v).getChildAt(i));
    }

    private static BufferedImage drawer(Theme t) throws Exception {
        Players.with(t).settings().set(HomeKeys.HIDDEN, Collections.singletonList("com.example.files/com.example.files.Main"));
        HomeActivity a = Stage.start(HomeActivity.class, null);
        Stage.picture(a);
        DockView dock = Stage.find(a.getWindow().getDecorView(), DockView.class);
        ((ViewGroup) dock).getChildAt(0).performClick();
        return Stage.picture(a);
    }

    private static BufferedImage welcome(Theme t) throws Exception {
        Players.with(t);
        FirstRunActivity a = Stage.start(FirstRunActivity.class, null);
        // On a new player everything is still missing.
        WelcomeView now = Stage.find(a.getWindow().getDecorView(), WelcomeView.class);
        ViewGroup page = (ViewGroup) now.getParent();
        page.removeView(now);
        page.addView(new WelcomeView(a, Palette.of(t), Arrays.asList(Manifest.permission.ACCESS_FINE_LOCATION, RadarNeeds.FILES),
                false, () -> { }, () -> { }));
        return Stage.picture(a);
    }
}
