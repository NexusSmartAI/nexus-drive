/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.Watch;
import com.hadesvault.radar.core.around.Lane;
import com.hadesvault.radar.core.around.Way;
import com.hadesvault.radar.core.detect.Kind;
import com.hadesvault.radar.core.feature.AlertLevel;
import com.hadesvault.radar.core.source.Place;

/**
 * Twenty seconds of made-up traffic that begin again without a jump: the car slows down, somebody walks over the road in front of it, and it
 * drives on. Only where things are and when an alert comes is made up here; how all of it looks and moves is the work of Radar.
 */
public final class Loop {
    /** Length of one round, in seconds. */
    public static final double ROUND = 20;
    /** When the alert is careful, when danger, and when it is over. Radar speaks of people only in slow traffic. */
    private static final double CAREFUL = 7, DANGER = 10, OVER = 14;
    /** When the left side is not watched. */
    private static final double DARK = 16, LIGHT = 19;
    /** He waits at the edge, walks over in front of the car and on behind the bus: second and metres to the right. */
    private static final double[][] WALK = {{0, 4.85}, {5, 4.85}, {7, 3.5}, {10, 1.35}, {14, -2}, {17.5, -5}, {20, -5}};
    /** How often front, rear, left and right are looked at, when for the first time, and how old a picture is when its answer comes. */
    private static final double[] EVERY = {5 / 3., 2, 2, 2.5}, FIRST = {.2, 1.1, .6, 1.5};
    private static final double LATE = .3;
    /** Radar looks for the lines of the lane only from here on. */
    private static final int LINES_KMH = 20;
    /** What is not there all the time comes and goes at these seconds; the drawing lets it stay a little longer. */
    private static final double COME = .2, GO = 18, DOG_COMES = 7, WALKER_COMES = 3.5, WALKER_GOES = 17;
    /** Radar forgets in less than 2.5 seconds what no camera sees any more. */
    private static final double FORGOTTEN = 1.95;
    private static final int AHEAD = 1, BEHIND = 2, BUS = 3, RIDER = 4, SMALL = 5, DOG = 6, WALKER = 7;

    private final PictureWords words;

    public Loop(PictureWords words) {
        this.words = words;
    }

    private static double mix(double a, double b, double k) {
        return a + (b - a) * k;
    }

    private static double ramp(double from, double to, double t) {
        double k = Math.max(0, Math.min(1, (t - from) / (to - from)));
        return k * k * (3 - 2 * k);
    }

    private static double inRound(double t) {
        return (t % ROUND + ROUND) % ROUND;
    }

    /** km/h */
    public static double speed(double time) {
        double t = inRound(time);
        return t < 7 ? mix(36, 14, ramp(2.6, 7, t)) : t < 14 ? mix(14, 5, ramp(7, 10, t)) : mix(5, 36, ramp(14, 19.5, t));
    }

    /** 0 nothing, 1 careful, 2 danger. */
    public static int level(double time) {
        double t = inRound(time);
        return t < CAREFUL || t >= OVER ? 0 : t < DANGER ? 1 : 2;
    }

    public static boolean leftWatched(double time) {
        double t = inRound(time);
        return t < DARK || t >= LIGHT;
    }

    /** What the alert says, empty without one. */
    public String text(double time) {
        return state(time, 0).say.alert;
    }

    private static double walk(double t) {
        int i = 1;
        while (i < WALK.length - 1 && t > WALK[i][0]) i++;
        return mix(WALK[i - 1][1], WALK[i][1], (t - WALK[i - 1][0]) / (WALK[i][0] - WALK[i - 1][0]));
    }

    /** Metres to the right and ahead. */
    private static double[] place(int id, double time) {
        double t = inRound(time);
        switch (id) {
            case AHEAD: return new double[]{.1, mix(9.4, 8.9, ramp(4, 9, t)) + .5 * ramp(15, 19, t)};
            case BEHIND: return new double[]{-.1, mix(-8, -6.8, ramp(3, 9, t)) - 1.2 * ramp(15, 19.5, t)};
            case BUS: return new double[]{-3.45, mix(4.5, 11.8, ramp(4, 13.5, t))};
            case RIDER: return new double[]{3, mix(-9, -2.9, ramp(0, 7, t)) + 4.9 * ramp(14.8, 19.5, t)};
            case SMALL: return new double[]{3.35, mix(7.6, 8.4, ramp(3, 8, t)) + 3 * ramp(15, 19.5, t)};
            case DOG: return new double[]{-4.6, -3.2};
            default:
                // The middle of nine moments close together, so that nobody starts or stops at once.
                double x = 0;
                for (int i = -4; i <= 4; i++) x += walk(Math.max(0, Math.min(ROUND, t + i * .1))) / 9;
                return new double[]{x, 4.3};
        }
    }

    /** @param round in each one the things are new, but for the two in the own lane */
    private static Examples.Street add(Examples.Street s, int id, int round, Kind kind, Way way, double t) {
        double[] at = place(id, t);
        // Not over the end of the round, where some of them begin again at another place.
        double before = Math.max(0, inRound(t) - .05);
        double after = Math.min(ROUND - .001, inRound(t) + .05);
        double[] a = place(id, before);
        double[] b = place(id, after);
        Lane lane = Math.abs(at[0]) < 1.75 ? Lane.OWN : at[0] < 0 ? Lane.LEFT : Lane.RIGHT;
        return s.add(kind, at[0], at[1], lane, way).as(id + 10 * round).goes((b[0] - a[0]) / (after - before), (b[1] - a[1]) / (after - before));
    }

    /** @param time in seconds. @param now the same moment on the clock of the drawing */
    CarState state(double time, long now) {
        double t = inRound(time);
        int kmh = (int) Math.round(speed(t));
        Examples.Street s = new Examples.Street(kmh).at(now);
        if (kmh < LINES_KMH) s.noLines();
        int round = Math.floorMod((int) Math.floor(time / ROUND), 100);
        add(s, AHEAD, 0, Kind.CAR, Way.SAME, t);
        add(s, BEHIND, 0, Kind.CAR, Way.SAME, t);
        if (t > COME && t < GO) {
            add(s, BUS, round, Kind.BUS, Way.SAME, t).form(2.5, 11);
            // Only its near end is seen at first.
            if (t < 9) s.openFront();
            add(s, RIDER, round, Kind.MOTORCYCLE, Way.SAME, t);
            // The name that the present model has for a three-wheeler.
            add(s, SMALL, round, Kind.VEHICLE, Way.SAME, t).form(1.3, 2.7);
        }
        // Only the camera at the left sees it, so it stays for a moment when that one is gone.
        if (t > DOG_COMES && t < DARK + FORGOTTEN) {
            add(s, DOG, round, Kind.DOG, Way.STANDING, t);
            if (t > DARK) s.unseen(Math.round((t - DARK) * 1000));
        }
        if (t > WALKER_COMES && t < WALKER_GOES) add(s, WALKER, round, Kind.PERSON, Way.CROSSING, t);
        AlertLevel level = level(t) == 2 ? AlertLevel.DANGER : level(t) == 1 ? AlertLevel.WARNING : AlertLevel.NONE;
        if (level != AlertLevel.NONE) s.alert(Place.FRONT, level);
        if (!leftWatched(t)) s.watch(Place.LEFT, Watch.NOT);
        long[] ages = new long[EVERY.length];
        for (int i = 0; i < ages.length; i++) ages[i] = Math.round(1000 * (LATE + (t + ROUND - FIRST[i]) % EVERY[i]));
        s.ages(ages[0], ages[1], ages[2], ages[3]);
        return s.state(level == AlertLevel.NONE ? CarState.Say.NOTHING : Examples.say(words, level, Kind.PERSON, Place.FRONT));
    }
}
