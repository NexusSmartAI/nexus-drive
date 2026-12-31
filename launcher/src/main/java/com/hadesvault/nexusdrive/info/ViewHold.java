/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.RadarNews.Side;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.nexusdrive.core.Views.View;

/**
 * What the camera card shows of the views of Radar. Each change costs a new picture behind the screen, so a view that comes and
 * goes must not draw it again and again. What Radar does not watch any more is shown at once; what it watches again has to stay
 * so for a while. So the card may say too little for some seconds, but never too much. No Android classes.
 */
final class ViewHold {
    /** From one picture to the next one that is not urgent. */
    static final long APART_MS = 2000;
    /** So long a lost view must be back without a change. With it a view that flickers gives two pictures in 4 seconds at most. */
    static final long BACK_MS = 4000;

    private static final Side[] SIDES = {Side.FRONT, Side.REAR, Side.LEFT, Side.RIGHT};

    private Views shown = Views.UNKNOWN;
    private Views said = Views.UNKNOWN;
    private final long[] changedMs = new long[Side.values().length];
    private final boolean[] lost = new boolean[changedMs.length];
    private boolean drawn;
    private long drawnMs;

    /** What the card shows now. */
    Views shown() {
        return shown;
    }

    /** @return whether the card has to be drawn again now */
    boolean says(Views v, long now) {
        for (Side s : SIDES) if (v.at(s) != said.at(s)) changedMs[s.ordinal()] = now;
        said = v;
        return look(now);
    }

    /** After the time of left(). @return whether the card has to be drawn again now */
    boolean look(long now) {
        Views next = shown;
        // The first word of Radar, and the end of it, do not wait.
        boolean all = shown.unknown() || said.unknown();
        for (Side s : SIDES) {
            if (said.at(s) == shown.at(s)) continue;
            boolean loses = loses(shown.at(s), said.at(s));
            if (!all && !loses && now < due(s)) continue;
            next = next.with(s, said.at(s));
            lost[s.ordinal()] = !all && loses;
        }
        if (next.equals(shown)) return false;
        shown = next;
        drawn = true;
        drawnMs = now;
        return true;
    }

    /** Until look() has something to do; -1 for never. */
    long left(long now) {
        long first = -1;
        for (Side s : SIDES) {
            if (said.at(s) == shown.at(s)) continue;
            long left = Math.max(0, due(s) - now);
            if (first < 0 || left < first) first = left;
        }
        return first;
    }

    private long due(Side s) {
        long due = drawn ? drawnMs + APART_MS : Long.MIN_VALUE;
        return lost[s.ordinal()] ? Math.max(due, changedMs[s.ordinal()] + BACK_MS) : due;
    }

    /** The card would say too much without this change. */
    private static boolean loses(View shown, View now) {
        return now == View.NOT || light(now) < light(shown);
    }

    private static int light(View v) {
        return v == View.YES ? 2 : v == View.PARTLY ? 1 : 0;
    }
}
