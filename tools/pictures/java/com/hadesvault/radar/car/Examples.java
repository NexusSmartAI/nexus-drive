/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.Watch;
import com.hadesvault.radar.core.Scene;
import com.hadesvault.radar.core.around.AroundThing;
import com.hadesvault.radar.core.around.Lane;
import com.hadesvault.radar.core.around.Places;
import com.hadesvault.radar.core.around.Traffic;
import com.hadesvault.radar.core.around.Way;
import com.hadesvault.radar.core.detect.Kind;
import com.hadesvault.radar.core.feature.AlertLevel;
import com.hadesvault.radar.core.source.Place;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What Radar sees in the examples. Everything is made up. Used by the pictures of the README and by tools/screens. */
final class Examples {
    /** The moment of all examples, on the clock of the places. */
    static final long NOW = 100_000;
    private static final AlertLevel NONE = AlertLevel.NONE;

    private Examples() {
    }

    /** Made-up things around the car, in metres to the right and ahead, as the engine tells them for cameras that it has measured. */
    static final class Street implements Places {
        private final List<AroundThing> all = new ArrayList<>();
        private final Scene[] scenes = {new Scene(), new Scene(), new Scene(), new Scene()};
        private final AlertLevel[] levels = {NONE, NONE, NONE, NONE};
        private final Watch[] watch = {Watch.YES, Watch.YES, Watch.YES, Watch.YES};
        /** Since the last look at front, rear, left and right gave an answer. */
        private long[] ages = {200, 1100, 500, 900};
        private final float kmh;
        private final boolean back;
        private boolean lines;
        private long now = NOW;

        Street(float kmh) {
            this(kmh, false);
        }

        /** @param back the own car reverses */
        Street(float kmh, boolean back) {
            this.kmh = kmh;
            this.back = back;
            lines = !back;
        }

        @Override
        public int read(long now, AroundThing[] out) {
            for (int i = 0; i < all.size(); i++) out[i] = all.get(i);
            return all.size();
        }

        @Override
        public long look(long now) {
            return all.size();
        }

        @Override
        public Traffic traffic() {
            return Traffic.LEFT_HAND;
        }

        /** Only while it stands an oncoming vehicle is turned. */
        @Override
        public boolean stands(long now) {
            return kmh == 0;
        }

        /** @param x to the right of the own middle, in metres. @param y ahead */
        Street add(Kind kind, double x, double y, Lane lane, Way way) {
            AroundThing t = new AroundThing();
            t.kind(kind);
            t.id = all.size() + 1;
            t.x = t.aside = (float) x;
            t.y = (float) y;
            t.lane = lane;
            t.way = way;
            t.confirmed = true;
            t.exact = true;
            t.state = AroundThing.State.SEEN;
            all.add(t);
            return this;
        }

        private AroundThing last() {
            return all.get(all.size() - 1);
        }

        /** Another moment than that of the examples, for what moves. */
        Street at(long ms) {
            now = ms;
            return this;
        }

        /** The last one keeps this number from moment to moment. Before {@link #alert}. */
        Street as(int id) {
            last().id = id;
            return this;
        }

        /** The last one goes so fast against the own car, in metres a second to the right and ahead. */
        Street goes(double aside, double ahead) {
            last().vx = (float) aside;
            last().vy = (float) ahead;
            return this;
        }

        /** The form of the last one, in metres. Radar can find it out also when the name says only "vehicle". */
        Street form(double wide, double along) {
            last().wide = (float) wide;
            last().along = (float) along;
            return this;
        }

        /** Nobody has seen the front end of the last one yet. */
        Street openFront() {
            last().openFront = true;
            return this;
        }

        /** No camera has seen the last one for so long. */
        Street unseen(long ms) {
            last().state = AroundThing.State.CARRIED;
            last().ageMs = (int) ms;
            return this;
        }

        /** The last one moves so fast, in metres a second. */
        Street moves(double speed) {
            last().speed = (float) speed;
            return this;
        }

        /** The place of the last one is not sure by so many metres. */
        Street rough(double along, double aside) {
            last().exact = false;
            last().errorAlong = (float) along;
            last().errorAside = (float) aside;
            return this;
        }

        /** The last one is not seen at this moment. */
        Street expected() {
            last().state = AroundThing.State.CARRIED;
            last().ageMs = 300;
            return this;
        }

        /** The last one is what the alert is about: it has its mark in the picture of this side. */
        Street alert(Place side, AlertLevel level) {
            AroundThing t = last();
            Scene s = scenes[side.ordinal()];
            s.count = 1;
            s.ids[0] = t.id;
            s.kinds[0] = t.kind;
            s.levels[0] = level;
            levels[side.ordinal()] = level;
            t.mark(side, t.id);
            return this;
        }

        Street watch(Place side, Watch how) {
            watch[side.ordinal()] = how;
            return this;
        }

        Street ages(long front, long rear, long left, long right) {
            ages = new long[]{front, rear, left, right};
            return this;
        }

        Street noLines() {
            lines = false;
            return this;
        }

        CarState state(CarState.Say say) {
            List<CarState.Camera> cameras = new ArrayList<>();
            for (Place p : CarState.SIDES) {
                int i = p.ordinal();
                boolean on = watch[i].watched();
                cameras.add(new CarState.Camera("rec:" + p, p, on, watch[i], on ? scenes[i] : null, false, levels[i], false, true, now - ages[i]));
            }
            return new CarState(cameras, say, null, this, now, new CarState.Drive(back, kmh, lines ? now : CarState.Drive.NO_LINES));
        }

        CarState state() {
            return state(CarState.Say.NOTHING);
        }
    }

    static CarState.Say say(PictureWords words, AlertLevel level, Kind kind, Place place) {
        String at = words.get("alert_at", words.kind(kind), words.get("place_" + place.name().toLowerCase(Locale.ROOT)));
        return new CarState.Say(level, words.get("alert_" + level.name().toLowerCase(Locale.ROOT), at), at, "", "");
    }

    /** Only names that the present model can give: a three-wheeler or a van is a Vehicle. One drives on the left here. */
    static Map<String, CarState> all(PictureWords words) {
        Map<String, CarState> all = new LinkedHashMap<>();
        all.put("road", road());
        all.put("waiting", jam(0).state());
        all.put("jam", jam(6).state());
        all.put("warning", new Street(12)
                .add(Kind.VEHICLE, -3, -.6, Lane.LEFT, Way.STANDING)
                .add(Kind.CAR, .1, -5.4, Lane.OWN, Way.SAME)
                .add(Kind.PERSON, .3, 4.2, Lane.OWN, Way.CROSSING).alert(Place.FRONT, AlertLevel.WARNING)
                .watch(Place.RIGHT, Watch.NOT)
                .state(say(words, AlertLevel.WARNING, Kind.PERSON, Place.FRONT)));
        all.put("danger", new Street(12)
                .add(Kind.VEHICLE, -3, -.6, Lane.LEFT, Way.SAME)
                .add(Kind.CAR, .1, -5.4, Lane.OWN, Way.SAME)
                .add(Kind.BUS, 3.6, -2, Lane.RIGHT, Way.SAME)
                .add(Kind.PERSON, .3, 3.6, Lane.OWN, Way.CROSSING).alert(Place.FRONT, AlertLevel.DANGER)
                .state(say(words, AlertLevel.DANGER, Kind.PERSON, Place.FRONT)));
        all.put("reversing", new Street(4, true)
                .add(Kind.CAR, -3, -.8, Lane.LEFT, Way.STANDING)
                .add(Kind.VEHICLE, 3.1, .8, Lane.RIGHT, Way.STANDING)
                .add(Kind.CAR, 3.1, -6.5, Lane.RIGHT, Way.STANDING)
                .add(Kind.PERSON, .4, -4, Lane.OWN, Way.STANDING).alert(Place.REAR, AlertLevel.DANGER)
                .state(say(words, AlertLevel.DANGER, Kind.PERSON, Place.REAR)));
        all.put("around", around(48, null).state());
        for (Place p : new Place[]{Place.LEFT, Place.RIGHT, Place.REAR}) {
            all.put(p.name().toLowerCase(Locale.ROOT), around(31, p).state(say(words, AlertLevel.WARNING, p == Place.REAR ? Kind.MOTORCYCLE : Kind.VEHICLE, p)));
        }
        all.put("one", new Street(20)
                .add(Kind.CAR, 3.35, -4.3, Lane.RIGHT, Way.SAME)
                .add(Kind.CAR, 0, 8.6, Lane.OWN, Way.SAME).state());
        all.put("riders", new Street(20)
                .add(Kind.BUS, -3.5, 4.6, Lane.LEFT, Way.SAME).form(2.5, 11)
                .add(Kind.MOTORCYCLE, -1.5, 5.4, Lane.OWN, Way.SAME)
                .add(Kind.MOTORCYCLE, 1.9, 2.9, Lane.RIGHT, Way.SAME)
                .add(Kind.CAR, .3, 9.6, Lane.OWN, Way.SAME)
                .add(Kind.PERSON, 3.9, 5.2, Lane.RIGHT, Way.STANDING)
                .add(Kind.DOG, 4.4, -1.4, Lane.RIGHT, Way.STANDING).state());
        all.put("unsure", new Street(24).noLines()
                .add(Kind.VEHICLE, .3, 5.2, Lane.OWN, Way.SAME).rough(1.1, .7)
                .add(Kind.OBJECT, 3.3, 3.6, Lane.RIGHT, Way.STANDING).rough(.9, .9)
                .add(Kind.PERSON, 5.6, -.8, Lane.ROADSIDE, Way.STANDING).rough(.8, .8)
                .add(Kind.VEHICLE, -.15, -4.6, Lane.OWN, Way.SAME).expected()
                .watch(Place.FRONT, Watch.PARTLY).watch(Place.REAR, Watch.PARTLY).watch(Place.LEFT, Watch.NOT).watch(Place.RIGHT, Watch.PARTLY)
                .ages(200, 2700, 500, 900).state());
        return all;
    }

    /** Somebody at every side. @param alert the side where one of them has come too near, or null */
    private static Street around(float kmh, Place alert) {
        Street s = new Street(kmh)
                .add(Kind.PERSON, -5.6, 5, Lane.ROADSIDE, Way.STANDING)
                .add(Kind.CAR, 0, 6.6, Lane.OWN, Way.SAME)
                .add(Kind.VEHICLE, 3.4, 5, Lane.RIGHT, Way.SAME);
        if (alert == Place.REAR) s.add(Kind.MOTORCYCLE, .3, -4, Lane.OWN, Way.SAME).moves(5).alert(alert, AlertLevel.WARNING);
        else s.add(Kind.CAR, 0, -5.4, Lane.OWN, Way.SAME);
        if (alert != Place.LEFT) s.add(Kind.MOTORCYCLE, -3.4, -1.6, Lane.LEFT, Way.SAME);
        if (alert != Place.RIGHT) s.add(Kind.MOTORCYCLE, 3.6, -2.2, Lane.RIGHT, Way.SAME);
        if (alert == Place.LEFT || alert == Place.RIGHT) {
            s.add(Kind.VEHICLE, alert == Place.LEFT ? -2.8 : 2.8, -.4, alert == Place.LEFT ? Lane.LEFT : Lane.RIGHT, Way.SAME).moves(3)
                    .alert(alert, AlertLevel.WARNING);
        }
        return s;
    }

    private static CarState road() {
        return new Street(60)
                .add(Kind.CAR, 0, 7.1, Lane.OWN, Way.SAME)
                .add(Kind.MOTORCYCLE, -2.4, 3.9, Lane.LEFT, Way.SAME).moves(14)
                .add(Kind.CAR, 3.6, 6.6, Lane.RIGHT, Way.ONCOMING).moves(14)
                .add(Kind.TRUCK, 3.75, -2.45, Lane.RIGHT, Way.ONCOMING).moves(14)
                .add(Kind.CAR, -3.5, -3, Lane.LEFT, Way.SAME).moves(14)
                .add(Kind.VEHICLE, .05, -4.95, Lane.OWN, Way.SAME).rough(.8, .35)
                .add(Kind.PERSON, -6.6, 3.2, Lane.ROADSIDE, Way.STANDING)
                .ages(200, 1400, 2300, 900).state();
    }

    private static Street jam(float kmh) {
        return new Street(kmh)
                .add(Kind.CAR, .05, 5.3, Lane.OWN, Way.SAME)
                .add(Kind.MOTORCYCLE, -1.75, 3, Lane.LEFT, Way.SAME).moves(2.4)
                .add(Kind.BUS, -3.6, -.9, Lane.LEFT, Way.SAME)
                .add(Kind.VEHICLE, 2.85, 2.75, Lane.RIGHT, Way.SAME)
                .add(Kind.CAR, 3, -2, Lane.RIGHT, Way.SAME)
                .add(Kind.VEHICLE, -.1, -4.9, Lane.OWN, Way.SAME)
                .add(Kind.MOTORCYCLE, 1.62, -3.2, Lane.RIGHT, Way.SAME)
                .add(Kind.PERSON, 5.9, .75, Lane.ROADSIDE, Way.STANDING)
                .add(Kind.VEHICLE, 6.1, -3.3, Lane.FAR_RIGHT, Way.SAME).expected()
                // Two more far ahead, for which there is no room.
                .add(Kind.CAR, 0, 11, Lane.OWN, Way.SAME)
                .add(Kind.CAR, .2, 17, Lane.OWN, Way.SAME)
                .ages(200, 1100, 500, 1900);
    }
}
