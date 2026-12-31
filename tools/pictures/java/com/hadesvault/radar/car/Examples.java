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
    private static final AlertLevel NONE = AlertLevel.NONE;

    private Examples() {
    }

    /** Made-up things around the car, in metres to the right and ahead, as the engine tells them for cameras that it has measured. */
    private static final class Street implements Places {
        private final List<AroundThing> all = new ArrayList<>();
        private final Scene[] scenes = {new Scene(), new Scene(), new Scene(), new Scene()};
        /** The own car. Only while it stands an oncoming vehicle has an arrow. */
        private final boolean stands;

        Street(boolean stands) {
            this.stands = stands;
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

        @Override
        public boolean stands(long now) {
            return stands;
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
            t.exact = Math.abs(y) < 12;
            t.state = AroundThing.State.SEEN;
            all.add(t);
            return this;
        }

        /** The last one is what the alert is about: it has its mark in the picture of this side. */
        Street alert(Place side, AlertLevel level) {
            AroundThing t = all.get(all.size() - 1);
            Scene s = scenes[side.ordinal()];
            s.count = 1;
            s.ids[0] = t.id;
            s.kinds[0] = t.kind;
            s.levels[0] = level;
            t.mark(side, t.id);
            return this;
        }

        /** @param dark the side that is not watched, or null. @param lit the side of the alert, or null */
        CarState state(CarState.Say say, Place dark, Place lit) {
            List<CarState.Camera> cameras = new ArrayList<>();
            for (Place p : CarState.SIDES) {
                boolean on = p != dark;
                cameras.add(new CarState.Camera("rec:" + p, p, on, on ? Watch.YES : Watch.NOT, on ? scenes[p.ordinal()] : null, false,
                        p == lit ? say.level : NONE, false, true));
            }
            return new CarState(cameras, say, null, this, 0);
        }
    }

    private static CarState.Say say(PictureWords words, AlertLevel level, Kind kind, String place) {
        String at = words.get("alert_at", words.kind(kind), words.get("place_" + place));
        return new CarState.Say(level, words.get("alert_" + level.name().toLowerCase(Locale.ROOT), at), at, "", "");
    }

    /** Only names that the present model can give: a three-wheeler or a van is a Vehicle. One drives on the left here. */
    static Map<String, CarState> all(PictureWords words) {
        Map<String, CarState> all = new LinkedHashMap<>();
        all.put("road", street(false));
        all.put("waiting", street(true));
        all.put("warning", new Street(true)
                .add(Kind.VEHICLE, -3, -.6, Lane.LEFT, Way.STANDING)
                .add(Kind.CAR, .1, -6.5, Lane.OWN, Way.SAME)
                .add(Kind.PERSON, .3, 4.2, Lane.OWN, Way.CROSSING).alert(Place.FRONT, AlertLevel.WARNING)
                .state(say(words, AlertLevel.WARNING, Kind.PERSON, "front"), Place.RIGHT, Place.FRONT));
        all.put("reversing", new Street(false)
                .add(Kind.CAR, -3, -.8, Lane.LEFT, Way.STANDING)
                .add(Kind.VEHICLE, 3.1, .8, Lane.RIGHT, Way.STANDING)
                .add(Kind.CAR, 3.1, -6.5, Lane.RIGHT, Way.STANDING)
                .add(Kind.PERSON, .4, -4, Lane.OWN, Way.STANDING).alert(Place.REAR, AlertLevel.DANGER)
                .state(say(words, AlertLevel.DANGER, Kind.PERSON, "rear"), null, Place.REAR));
        all.put("around", around(CarState.Say.NOTHING, null));
        for (Place p : new Place[]{Place.LEFT, Place.RIGHT}) {
            String side = p.name().toLowerCase(Locale.ROOT);
            all.put(side, around(say(words, AlertLevel.WARNING, Kind.VEHICLE, side), p));
        }
        return all;
    }

    /** Somebody at every side. @param alert the side where one of them has come too near, or null */
    private static CarState around(CarState.Say say, Place alert) {
        Street s = new Street(false)
                .add(Kind.PERSON, -4.6, 5.6, Lane.ROADSIDE, Way.STANDING)
                .add(Kind.CAR, 0, 6.6, Lane.OWN, Way.SAME)
                .add(Kind.VEHICLE, 3.4, 5, Lane.RIGHT, Way.SAME)
                .add(Kind.CAR, 0, -6.8, Lane.OWN, Way.SAME);
        if (alert != Place.LEFT) s.add(Kind.MOTORCYCLE, -3.4, -1.6, Lane.LEFT, Way.SAME);
        if (alert != Place.RIGHT) s.add(Kind.MOTORCYCLE, 3.6, -2.2, Lane.RIGHT, Way.SAME);
        if (alert != null) s.add(Kind.VEHICLE, alert == Place.LEFT ? -3 : 3, -.4, alert == Place.LEFT ? Lane.LEFT : Lane.RIGHT, Way.SAME).alert(alert, AlertLevel.WARNING);
        return s.state(say, null, alert);
    }

    /** The same things while the own car drives, and while it waits in traffic. */
    private static CarState street(boolean stands) {
        return new Street(stands)
                .add(Kind.CAR, .1, 7.5, Lane.OWN, Way.SAME)
                .add(Kind.VEHICLE, 3.4, 6, Lane.RIGHT, Way.ONCOMING)
                .add(Kind.BUS, 3.5, -2.6, Lane.RIGHT, Way.ONCOMING)
                .add(Kind.MOTORCYCLE, -1.8, 4.6, Lane.UNCLEAR, Way.SAME)
                .add(Kind.PERSON, -5, 7.5, Lane.ROADSIDE, Way.STANDING)
                .add(Kind.MOTORCYCLE, -2.7, -.8, Lane.LEFT, Way.SAME)
                .add(Kind.VEHICLE, 0, -7, Lane.OWN, Way.SAME)
                .state(CarState.Say.NOTHING, null, null);
    }
}
