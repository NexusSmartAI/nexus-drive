/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Decides which value to ask for next. Quick values come more often than slow ones; when the adapter cannot keep up,
 * all intervals are stretched by the same factor, so that no value starves. One thread only.
 */
final class PollScheduler {
    /** WIDGET: only the small widget is visible. DASHBOARD: the full screen is. */
    enum Rate { WIDGET, DASHBOARD }

    /** A value that fails this many times in a row is left alone for a while. */
    static final int MISSES = 3;
    static final long REST_MS = 60_000;
    /** The part of the time in which the adapter may be busy. */
    private static final double MAX_BUSY = 0.8;
    private static final long NEVER = Long.MIN_VALUE;

    private static final class Slot {
        long last = NEVER;
        long restUntil = NEVER;
        int misses;
    }

    private final Map<Metric, Slot> slots = new EnumMap<>(Metric.class);
    private final Set<Metric> wanted = EnumSet.noneOf(Metric.class);
    private Metric focus;
    private Rate rate = Rate.WIDGET;
    private double tookMs = 100;

    /** @param focus the value shown as a graph, or null */
    void plan(Collection<Metric> metrics, Metric focus, Rate rate) {
        wanted.clear();
        wanted.addAll(metrics);
        this.focus = focus;
        this.rate = rate;
        for (Metric m : wanted) slots.computeIfAbsent(m, k -> new Slot());
    }

    /** The value that is most overdue, or null when nothing is due yet. */
    Metric next(long now) {
        double stretch = stretch();
        Metric best = null;
        double most = 1;
        for (Metric m : wanted) {
            Slot s = slots.get(m);
            if (s.restUntil != NEVER && now < s.restUntil) continue;
            double overdue = s.last == NEVER ? Double.MAX_VALUE : (now - s.last) / (interval(m) * stretch);
            if (overdue > most || best == null && overdue >= 1) {
                most = overdue;
                best = m;
            }
        }
        return best;
    }

    /** Milliseconds until next() may give something, 1 to 5000. */
    long pause(long now) {
        double stretch = stretch();
        long least = 5000;
        for (Metric m : wanted) {
            Slot s = slots.get(m);
            long due = s.last == NEVER ? now : s.last + (long) Math.ceil(interval(m) * stretch);
            if (s.restUntil != NEVER) due = Math.max(due, s.restUntil);
            least = Math.min(least, due - now);
        }
        return Math.max(1, least);
    }

    void answered(Metric m, long now, long took) {
        Slot s = done(m, now, took);
        s.misses = 0;
        s.restUntil = NEVER;
    }

    void missed(Metric m, long now, long took) {
        Slot s = done(m, now, took);
        if (++s.misses >= MISSES) {
            // One more failure after the rest is enough for the next rest.
            s.misses = MISSES - 1;
            s.restUntil = now + REST_MS;
        }
    }

    /** The longest time between two readings of the same value now. */
    long longestInterval() {
        long most = 0;
        for (Metric m : wanted) most = Math.max(most, interval(m));
        return (long) (most * stretch());
    }

    private Slot done(Metric m, long now, long took) {
        Slot s = slots.computeIfAbsent(m, k -> new Slot());
        s.last = now;
        tookMs += (Math.max(1, Math.min(5000, took)) - tookMs) * 0.2;
        return s;
    }

    private long interval(Metric m) {
        boolean full = rate == Rate.DASHBOARD;
        if (full && m == focus) return 250;
        switch (m.pace) {
            case FAST: return full ? 400 : 1000;
            case NORMAL: return full ? 1000 : 3000;
            default: return full ? 4000 : 10_000;
        }
    }

    private double stretch() {
        double busy = 0;
        for (Metric m : wanted) busy += tookMs / interval(m);
        return Math.max(1, busy / MAX_BUSY);
    }
}
