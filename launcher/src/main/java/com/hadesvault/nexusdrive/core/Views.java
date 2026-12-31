/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.Arrays;

/** Whether Radar looks at each side of the car, as Radar itself says. It never changes: a new word of Radar is a new object. */
public final class Views {
    /** In the order of RadarContract.WATCH_... */
    public enum View {
        /** Radar is stopped or not connected, or has not said it. */
        UNKNOWN,
        STARTING,
        /** One of two cameras of the side is not watched. */
        PARTLY,
        YES,
        NOT;

        /** At least by one camera. */
        public boolean watched() {
            return this == PARTLY || this == YES;
        }
    }

    public static final Views UNKNOWN = new Views(View.UNKNOWN, View.UNKNOWN, View.UNKNOWN, View.UNKNOWN);

    private static final View[] NUMBERS = View.values();

    /** The place 0 belongs to Side.UNKNOWN and stays empty. */
    private final View[] sides;

    public Views(View front, View rear, View left, View right) {
        this(new View[]{View.UNKNOWN, front, rear, left, right});
    }

    private Views(View[] sides) {
        this.sides = sides;
    }

    /** As Radar sends it. A number of a later version is UNKNOWN. */
    public static Views of(int front, int rear, int left, int right) {
        return new Views(view(front), view(rear), view(left), view(right));
    }

    private static View view(int number) {
        return number >= 0 && number < NUMBERS.length ? NUMBERS[number] : View.UNKNOWN;
    }

    public View at(RadarNews.Side s) {
        return sides[s.ordinal()];
    }

    public Views with(RadarNews.Side s, View v) {
        View[] now = sides.clone();
        now[s.ordinal()] = v;
        return new Views(now);
    }

    /** Nothing is known of any side. */
    public boolean unknown() {
        return equals(UNKNOWN);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Views && Arrays.equals(sides, ((Views) o).sides);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(sides);
    }

    @Override
    public String toString() {
        return Arrays.toString(Arrays.copyOfRange(sides, 1, sides.length));
    }
}
