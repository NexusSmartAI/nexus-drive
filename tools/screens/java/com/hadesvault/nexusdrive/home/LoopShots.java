/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.radar.car.Loop;
import com.hadesvault.radar.car.RadarScene;

import java.awt.image.BufferedImage;

import screens.Shots;
import screens.Stage;

/**
 * The moving and still pictures of the README files and of the website, in twice the size of the screen: the real home screen and the
 * real drawing of Radar, with the made-up traffic of {@link Loop}. tools/pictures/moving.py packs them.
 */
final class LoopShots {
    /** Pictures a second; RATE in moving.py. */
    private static final int RATE = 15;
    /** The loop begins and ends in calm traffic, and after the 4 seconds for which the 360 card waits before it calls a side watched again. */
    private static final double START = 3.2;
    private static final double NORMAL = 2.5, CAREFUL = 8.5, DANGER = 11.5, NOT_WATCHED = 17;
    /** The same place as in the alert, before the person comes. */
    private static final double CALM = 2.6;
    /** Radar alone. */
    private static final int WIDE = 780, HIGH = 488;
    /** Radar on the home screen. */
    private static final int HOME_WIDE = 720;

    private LoopShots() {
    }

    static void shots(Shots s) {
        int count = (int) Math.round(Loop.ROUND * RATE);
        s.film("home", count, 2560, 1440, 2, () -> {
            HomeShots.Home home = HomeShots.drive(Theme.GRAPHITE, START);
            home.picture();
            return i -> {
                home.moment(START + (double) i / RATE);
                return Stage.next(home.activity, 1000 / RATE);
            };
        });
        s.film("radar", count, 2 * WIDE, 2 * HIGH, 2, () -> {
            RadarScene.Moving road = RadarScene.moving(Stage.app(), Theme.GRAPHITE.name(), START);
            return i -> {
                road.to(START + (double) i / RATE);
                return alone(road, WIDE);
            };
        });
        still(s, "home-still", () -> HomeShots.drive(Theme.GRAPHITE, NORMAL).picture());
        still(s, "home-dusk", () -> HomeShots.drive(Theme.DUSK, NORMAL).picture());
        still(s, "home-teal", () -> HomeShots.drive(Theme.TEAL, NORMAL).picture());
        still(s, "home-car", () -> HomeShots.drive(Theme.GRAPHITE, NORMAL).car().picture());
        still(s, "home-map", () -> HomeShots.drive(Theme.GRAPHITE, NORMAL).page(WidgetSpec.MAP).picture());
        still(s, "home-map-danger", () -> HomeShots.drive(Theme.GRAPHITE, DANGER).page(WidgetSpec.MAP).picture());
        still(s, "home-map-careful", () -> HomeShots.drive(Theme.GRAPHITE, CAREFUL).page(WidgetSpec.MAP).picture());
        still(s, "home-not-watched", () -> HomeShots.drive(Theme.GRAPHITE, NOT_WATCHED).picture());
        still(s, "home-phone", () -> HomeShots.drive(Theme.GRAPHITE, NORMAL).page(WidgetSpec.PHONE).picture());
        for (Theme t : Theme.values()) {
            // The website draws the speed itself, because it changes there.
            still(s, "web-" + t.name().toLowerCase(), () -> HomeShots.drive(t, NORMAL).front("", Float.NaN, 6).picture());
        }
        radar(s, "radar-normal", WIDE, NORMAL);
        radar(s, "radar-careful", WIDE, CAREFUL);
        radar(s, "radar-danger", WIDE, DANGER);
        radar(s, "radar-not-watched", WIDE, NOT_WATCHED);
        radar(s, "road", HOME_WIDE, 2);
        radar(s, "road-calm", HOME_WIDE, CALM);
        radar(s, "road-danger", HOME_WIDE, 12);
        radar(s, "road-not-watched", HOME_WIDE, NOT_WATCHED);
        for (String scene : new String[]{"one", "riders"}) {
            s.add("still/road-" + scene, 2 * HOME_WIDE, 2 * HIGH, 2, () -> {
                Bitmap b = Bitmap.createBitmap(2 * HOME_WIDE, 2 * HIGH, Bitmap.Config.ARGB_8888);
                RadarScene.draw(new Canvas(b), Stage.app(), 2 * HOME_WIDE, 2 * HIGH, scene, Theme.GRAPHITE.name());
                return b.image();
            });
        }
    }

    private static void still(Shots s, String name, Shots.Shot shot) {
        s.add("still/" + name, 2560, 1440, 2, shot);
    }

    private static void radar(Shots s, String name, int wide, double time) {
        s.add("still/" + name, 2 * wide, 2 * HIGH, 2, () -> alone(RadarScene.moving(Stage.app(), Theme.GRAPHITE.name(), time), wide));
    }

    private static BufferedImage alone(RadarScene.Moving road, int wide) {
        Bitmap b = Bitmap.createBitmap(2 * wide, 2 * HIGH, Bitmap.Config.ARGB_8888);
        road.draw(new Canvas(b), 2 * wide, 2 * HIGH);
        return b.image();
    }
}
