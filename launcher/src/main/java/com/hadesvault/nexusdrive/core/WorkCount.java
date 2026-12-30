/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.Map;
import java.util.TreeMap;

/**
 * Counts what the home screen costs, for the diagnostics: time until the first picture, work on the main thread, and
 * pictures of the home screen and of each card. Only counts and times, kept in memory. Free of Android; main thread only.
 */
public final class WorkCount {
    /** Less than this says nothing about a minute. */
    static final long LEAST_MS = 10_000;

    private final Map<String, Long> cards = new TreeMap<>();
    private long processMs = -1;
    private long appMs = -1;
    private long since = -1;
    private long shownMs;
    private long hiddenMs;
    private boolean shown;
    private long shownCalls;
    private long hiddenCalls;
    private long frames;

    /**
     * The first picture of the home screen. Later ones do not count.
     *
     * @param processMs since Android has made the process
     * @param appMs     since our own code has begun
     */
    public void first(long processMs, long appMs) {
        if (this.processMs >= 0) return;
        this.processMs = Math.max(0, processMs);
        this.appMs = Math.max(0, appMs);
    }

    /** The home screen can be seen from now on, or not any more. */
    public void shown(boolean on, long now) {
        add(now);
        shown = on;
    }

    /** One piece of work that Exec has given to the main thread. */
    void call() {
        if (shown) shownCalls++;
        else hiddenCalls++;
    }

    /** One picture of the home screen. */
    public void frame() {
        frames++;
    }

    /** One picture in which this card has changed. */
    public void card(String id) {
        cards.merge(id, 1L, Long::sum);
    }

    void collect(long now, DiagnosticsSource.Out out) {
        add(now);
        out.number("process_to_first_picture_ms", processMs);
        out.number("app_to_first_picture_ms", appMs);
        out.number("home_seconds", shownMs / 1000);
        out.number("away_seconds", hiddenMs / 1000);
        out.number("calls_a_minute", perMinute(shownCalls, shownMs));
        out.number("calls_a_minute_away", perMinute(hiddenCalls, hiddenMs));
        out.number("pictures_a_minute", perMinute(frames, shownMs));
        for (Map.Entry<String, Long> c : cards.entrySet()) {
            out.number("pictures_a_minute_" + c.getKey(), perMinute(c.getValue(), shownMs));
        }
    }

    private void add(long now) {
        if (since >= 0) {
            long ms = Math.max(0, now - since);
            if (shown) shownMs += ms;
            else hiddenMs += ms;
        }
        since = now;
    }

    /** -1 while the time is too short. */
    static long perMinute(long count, long ms) {
        return ms < LEAST_MS ? -1 : Math.round(count * 60_000.0 / ms);
    }
}
