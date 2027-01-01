/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.StatusBoard;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.info.FrontParts;
import com.hadesvault.nexusdrive.map.Town;
import com.hadesvault.nexusdrive.obd.CarParts;
import com.hadesvault.radar.car.Loop;
import com.hadesvault.radar.car.RadarScene;
import com.hadesvault.radar.client.RadarContract;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.function.BiConsumer;

import screens.Packages;
import screens.Shots;
import screens.Stage;

/** The home screen, as its real activity shows it, with the values of the samples. */
final class HomeShots {
    private static final String[] CAR = {"coolant", "battery", "fuel_level", "engine_speed"};

    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            s.add(Players.number(t) + "-home", () -> evening(t).picture());
            s.add(Players.number(t) + "-warning", () -> warning(t).picture());
            s.add(Players.number(t) + "-map", () -> car(t).picture());
            for (RadarNews.Side side : new RadarNews.Side[]{RadarNews.Side.FRONT, RadarNews.Side.RIGHT, RadarNews.Side.REAR}) {
                s.add(Players.number(t) + "-warning-" + side.name().toLowerCase(), () -> warning(t, side).picture());
            }
            s.add(Players.number(t) + "-map-warning", () -> warning(t).page(WidgetSpec.MAP).picture());
            s.add(Players.number(t) + "-phone", () -> car(t).page(WidgetSpec.PHONE).picture());
            s.add(Players.number(t) + "-reversing", () -> reversing(t).picture());
            s.add(Players.number(t) + "-danger", () -> night(t, 12).radar("danger").warn(RadarNews.Side.FRONT, 3, "Danger: Person, front").picture());
            s.add(Players.number(t) + "-jam", () -> night(t, 6).radar("jam").picture());
            s.add(Players.number(t) + "-road", () -> night(t, 60).radar("road").picture());
            s.add(Players.number(t) + "-unsure", () -> night(t, 24).radar("unsure").picture());
            s.add(Players.number(t) + "-not-watching", () -> night(t, 24).radarStopped().picture());
            s.add(Players.number(t) + "-home-danger", () -> evening(t).page(WidgetSpec.MAP).warn(RadarNews.Side.REAR, 3, "Danger: Person, rear").picture());
        }
        for (int[] size : new int[][]{{1024, 600}, {800, 480}}) {
            int w = size[0];
            int h = size[1];
            s.add("home-" + w, w, h, 1, () -> evening(Theme.DUSK).picture());
            s.add("home-" + w + "-car", w, h, 1, () -> car(Theme.DUSK).picture());
            s.add("home-" + w + "-phone", w, h, 1, () -> evening(Theme.GRAPHITE).page(WidgetSpec.PHONE).picture());
            s.add("home-" + w + "-warning", w, h, 1, () -> warning(Theme.DUSK).page(WidgetSpec.MAP).picture());
            s.add("radar-" + w + "-jam", w, h, 1, () -> night(Theme.GRAPHITE, 6).radar("jam").picture());
            s.add("radar-" + w + "-warning", w, h, 1, () -> warning(Theme.GRAPHITE).picture());
            s.add("radar-" + w + "-reversing", w, h, 1, () -> reversing(Theme.GRAPHITE).picture());
            s.add("radar-" + w + "-unsure", w, h, 1, () -> night(Theme.GRAPHITE, 24).radar("unsure").picture());
        }
        s.add("radar-right-warning", () -> new Home(Theme.GRAPHITE, HomeKeys.Side.RIGHT).connected().weather("PARTLY", false, "24°", "").front("31", 31 / 160f, 6)
                .trip().clock(21, 40).radar("left").warn(RadarNews.Side.LEFT, 2, "Careful: Vehicle, left").picture());
        s.add("home-right", () -> right(false));
        s.add("home-right-warning", () -> right(true));
        s.add("home-right-800", 800, 480, 1, () -> right(true));
        s.add("home-scrolls", 800, 480, 1.5f, () -> evening(Theme.TEAL).picture());
        s.add("home-upright", 600, 1024, 1, () -> evening(Theme.GRAPHITE).picture());
        s.add("home-upright-wide", 800, 1280, 1, () -> evening(Theme.GRAPHITE).picture());
        s.add("home-upright-narrow", 480, 800, 1.5f, () -> evening(Theme.GRAPHITE).picture());
        s.add("home-turned", 600, 1024, 1, HomeShots::turned);
        s.add("home-first-swipe", HomeShots::firstSwipe);
        s.add("home-only-radar", () -> few(WidgetSpec.WEATHER, WidgetSpec.SPEED, WidgetSpec.OBD, WidgetSpec.MAP, WidgetSpec.PHONE, WidgetSpec.CAMERA));
        s.add("home-no-side", () -> few(WidgetSpec.PHONE, WidgetSpec.CAMERA));
        s.add("home-no-weather", () -> few(WidgetSpec.WEATHER, WidgetSpec.CAMERA));
        s.add("home-no-car-data", () -> few(WidgetSpec.OBD, WidgetSpec.MAP));
        s.add("home-nothing", () -> new Home(Theme.GRAPHITE, null).picture());
        s.add("home-nothing-800", 800, 480, 1, () -> new Home(Theme.GRAPHITE, null).picture());
        s.add("home-front", () -> evening(Theme.GRAPHITE).page(WidgetSpec.MAP).warn(RadarNews.Side.FRONT, 2, "Careful: Person, front").picture());
        s.add("home-both-sides", () -> evening(Theme.TEAL).page(WidgetSpec.MAP).warn(RadarNews.Side.UNKNOWN, 2,
                "Careful: Vehicle, left, and one more person, right").picture());
        for (int w : new int[]{1280, 800}) {
            s.add("home-media-" + w, w, w == 800 ? 480 : 720, 1, () -> {
                Core core = Players.with(Theme.GRAPHITE);
                core.settings().set(HomeKeys.shown(WidgetSpec.MEDIA), true);
                Home home = new Home(core, null);
                home.card(WidgetSpec.MEDIA).content(FrontParts.media(home.activity, core.theme().palette(), "A song with a long name", "Its singer"));
                return home.picture();
            });
        }
        s.add("home-pressed", () -> {
            Home home = evening(Theme.GRAPHITE);
            home.dock().getChildAt(0).setPressed(true);
            Stage.find(home.dock(), RailIcon.class).setPressed(true);
            home.card(WidgetSpec.WEATHER).getChildAt(0).setPressed(true);
            ((ViewGroup) home.card(WidgetSpec.OBD).getChildAt(0)).getChildAt(0).setPressed(true);
            return home.picture();
        });
        s.add("home-drawer", () -> {
            Home home = evening(Theme.GRAPHITE);
            home.dock().getChildAt(0).performClick();
            return home.picture();
        });
        for (String kind : FrontParts.kinds()) {
            for (boolean day : new boolean[]{true, false}) {
                s.add("sky-" + kind.toLowerCase() + (day ? "" : "-night"), () -> evening(Theme.GRAPHITE).weather(kind, day, "-12°", day ? "" : "2 h").picture());
            }
        }
    }

    static Home evening(Theme t) throws Exception {
        return new Home(t, null).connected().weather("PARTLY", true, "24°", "").front("48", 48 / 160f, 6).trip().clock(18, 12).radar("around");
    }

    /** A drive through made-up traffic. @param time second of the {@link Loop} */
    static Home drive(Theme t, double time) throws Exception {
        Home home = new Home(t, null).connected().weather("PARTLY", true, "24°", "").trip().clock(18, 12);
        home.road = RadarScene.moving(home.activity, t.name(), time);
        home.radar(home.road);
        return home.moment(time);
    }

    private static Home night(Theme t, int kmh) throws Exception {
        return new Home(t, null).connected().weather("RAIN", false, "24°", "").front("" + kmh, kmh / 160f, 6).trip().clock(22, 26);
    }

    private static Home reversing(Theme t) throws Exception {
        return night(t, 4).radar("reversing").warn(RadarNews.Side.REAR, 3, "Danger: Person, rear");
    }

    private static Home warning(Theme t) throws Exception {
        return warning(t, RadarNews.Side.LEFT);
    }

    private static Home warning(Theme t, RadarNews.Side side) throws Exception {
        String at = side.name().toLowerCase();
        boolean front = side == RadarNews.Side.FRONT;
        int kmh = front ? 12 : 31;
        return new Home(t, null).connected().weather("PARTLY", false, "24°", "").front("" + kmh, kmh / 160f, 6).trip().clock(21, 40)
                .radar(front ? "warning" : at).warn(side, 2, "Careful: " + (front ? "Person, " : side == RadarNews.Side.REAR ? "Motorcycle, " : "Vehicle, ") + at);
    }

    static Home car(Theme t) throws Exception {
        return new Home(t, null).connected().weather("PARTLY", true, "24°", "").front("92", 92 / 160f, 6).car().clock(9, 41)
                .radar("around").page(WidgetSpec.MAP);
    }

    /** The owner has switched some widgets off. */
    private static BufferedImage few(String... off) throws Exception {
        Core core = Players.with(Theme.GRAPHITE);
        for (String id : off) core.settings().set(HomeKeys.shown(id), false);
        Home home = new Home(core, null).connected().clock(18, 12);
        if (home.card(WidgetSpec.SPEED) != null) home.front("48", 48 / 160f, 6);
        return home.radar("around").picture();
    }

    /** Turning the player must leave the same screen as a start that way round, also for what changes afterwards. */
    private static BufferedImage turned() throws Exception {
        Home home = evening(Theme.GRAPHITE);
        home.picture();
        for (int[] size : new int[][]{{1280, 720}, {600, 1024}, {1280, 720}}) {
            Stage.width = size[0];
            Stage.height = size[1];
            home.picture();
        }
        home.core.theme().choose(Theme.DUSK);
        BufferedImage after = home.page(WidgetSpec.PHONE).page("").picture();
        for (String id : new String[]{WidgetSpec.CAMERA, WidgetSpec.PHONE}) {
            WidgetCard c = home.card(id);
            if (!(c.getParent().getParent() instanceof Pages)) throw new AssertionError(id + " is no page");
            if (c.getChildAt(0).isLayoutRequested()) throw new AssertionError(id + " still waits for its layout");
        }
        return after;
    }

    /** The middle of the first swipe to the phone: its card must be there before it is seen for the first time. */
    private static BufferedImage firstSwipe() throws Exception {
        Home home = evening(Theme.GRAPHITE);
        if (home.card(WidgetSpec.PHONE).still == null) throw new AssertionError("no card before the first swipe");
        home.picture();
        View camera = (View) home.card(WidgetSpec.CAMERA).getParent();
        View phone = (View) home.card(WidgetSpec.PHONE).getParent();
        phone.setVisibility(View.VISIBLE);
        camera.setTranslationX(-camera.getWidth() / 2f);
        phone.setTranslationX(phone.getWidth() / 2f);
        return home.picture();
    }

    private static BufferedImage right(boolean warning) throws Exception {
        Home home = new Home(Theme.DUSK, HomeKeys.Side.RIGHT).connected().weather("RAIN", true, "7°", "").front("108", 108 / 160f, 1)
                .trip().clock(18, 12).radar(warning ? "left" : "around");
        if (warning) home.page(WidgetSpec.MAP).warn(RadarNews.Side.LEFT, 2, "Careful: Vehicle, left");
        return home.picture();
    }

    /** One home screen that has come to rest and then gets its values. */
    static final class Home {
        private final Town town;
        final Core core;
        final HomeActivity activity;
        final View decor;
        final HomePane pane;
        /** Only in {@link #drive}. */
        private RadarScene.Moving road;

        Home(Theme t, HomeKeys.Side driver) throws Exception {
            this(Players.with(t), driver);
        }

        Home(Core core, HomeKeys.Side driver) throws Exception {
            this.core = core;
            if (driver != null) core.settings().set(HomeKeys.DRIVER_SIDE, driver);
            ((Packages) Stage.packages()).add("com.google.android.apps.maps", "Maps");
            town = Town.open(core);
            activity = Stage.start(HomeActivity.class, null);
            decor = activity.getWindow().getDecorView();
            Stage.picture(activity);
            pane = Stage.find(decor, HomePane.class);
        }

        BufferedImage picture() throws Exception {
            return Stage.picture(activity);
        }

        DockView dock() {
            return Stage.find(decor, DockView.class);
        }

        WidgetCard card(String id) {
            return card(decor, id);
        }

        private static WidgetCard card(View in, String id) {
            if (in instanceof WidgetCard && ((WidgetCard) in).spec.id.equals(id)) return (WidgetCard) in;
            if (!(in instanceof ViewGroup)) return null;
            for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
                WidgetCard c = card(((ViewGroup) in).getChildAt(i), id);
                if (c != null) return c;
            }
            return null;
        }

        /** What moves is set by hand from here on. */
        Home clock(int hour, int minute) throws Exception {
            Field second = HomeActivity.class.getDeclaredField("second");
            second.setAccessible(true);
            ((Cancel) second.get(activity)).cancel();
            Stage.find(decor, StripView.class).tick(LocalDateTime.of(2030, 1, 1, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
            return this;
        }

        Home connected() throws Exception {
            Field f = HomeActivity.class.getDeclaredField("connections");
            f.setAccessible(true);
            Connections c = (Connections) f.get(activity);
            Field net = Connections.class.getDeclaredField("net");
            net.setAccessible(true);
            net.set(c, Connections.Net.WIFI);
            Field bluetooth = Connections.class.getDeclaredField("bluetooth");
            bluetooth.setAccessible(true);
            bluetooth.set(c, true);
            core.status().set(StatusBoard.Light.GPS, StatusBoard.Level.OFF);
            core.status().set(StatusBoard.Light.GPS, StatusBoard.Level.ON);
            return this;
        }

        Home weather(String kind, boolean day, String temperature, String age) {
            WidgetCard card = card(WidgetSpec.WEATHER);
            card.content(FrontParts.weather(activity, core.theme().palette(), s -> {
                card.still = s;
                pane.stillChanged(card);
            }, kind, day, temperature, age));
            return this;
        }

        Home front(String speed, float part, int step) {
            FrontParts.speed(decor, speed, part, step);
            return this;
        }

        Home trip() {
            CarParts.trip(decor, 76, 52_000, 41);
            return this;
        }

        Home car() {
            WidgetCard card = card(WidgetSpec.OBD);
            card.content(CarParts.values(activity, core.theme().palette(), s -> {
                card.still = s;
                pane.stillChanged(card);
            }, CAR, 88, 14.1, 62, 1850));
            return this;
        }

        Home page(String id) throws Exception {
            pane.page(id);
            Stage.picture(activity);
            if (id.equals(WidgetSpec.MAP)) town.drive(decor, 9, false);
            return this;
        }

        /** Everything that changes with the time of the loop. */
        Home moment(double time) {
            long kmh = Math.round(Loop.speed(time));
            front("" + kmh, (float) Loop.speed(time) / 160, 6);
            road.to(time);
            int level = Loop.level(time);
            core.radarNews().warning(RadarNews.Side.FRONT, level == 2 ? RadarContract.LEVEL_DANGER : level == 1 ? RadarContract.LEVEL_WARNING
                    : RadarContract.LEVEL_NONE, road.loop().text(time));
            core.radarNews().views(Views.of(3, 3, Loop.leftWatched(time) ? 3 : 4, 3));
            return this;
        }

        private void radar(BiConsumer<View, Canvas> draws) {
            card(WidgetSpec.RADAR).content(FrontParts.radar(activity, core.theme().palette(), draws));
            core.radarNews().watching(true);
        }

        /** @param scene what Radar sees, see Examples */
        Home radar(String scene) throws Exception {
            radar(RadarScene.of(activity, scene, core.theme().palette().theme.name()));
            // As in the scenes of Examples.
            core.radarNews().views(scene.equals("unsure") ? Views.of(2, 2, 4, 2) : scene.equals("warning") ? Views.of(3, 3, 3, 4)
                    : Views.of(3, 3, 3, 3));
            return this;
        }

        Home radarStopped() {
            card(WidgetSpec.RADAR).content(FrontParts.radarStopped(activity, core.theme().palette()));
            core.radarNews().watching(false);
            return this;
        }

        Home warn(RadarNews.Side side, int level, String text) {
            assert level >= RadarContract.LEVEL_WARNING;
            core.radarNews().warning(side, level, text);
            return this;
        }
    }
}
