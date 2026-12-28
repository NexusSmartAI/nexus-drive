/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Cancel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Decides which piece of the online map is read from the disk or asked from the server, and when. Only pieces that
 * the visible map wants now are asked for, at most two at a time. After a failure all wait, longer each time.
 * Main thread only.
 */
final class OnlineTiles {
    enum Disk { NONE, FRESH, OLD }

    enum Net {
        OK,
        /** The server has no such piece, or its answer was no picture. */
        MISSING,
        /** The server does not want to be asked now. */
        REFUSED,
        NO_LINE
    }

    interface Env {
        /** The user allows the online map. */
        boolean on();

        /** How many may load at a time now, 2 at most. */
        int lines();

        long elapsed();

        Cancel later(long delayMs, Runnable r);

        /** Whether the finished piece is in the memory. */
        boolean ready(long key);

        /** Reads a piece into the memory. The answer comes later, always. */
        void read(long key, Consumer<Disk> done);

        /** Loads a piece into the memory and onto the disk. The answer comes later, always. */
        void load(long key, Consumer<Net> done);
    }

    static final int MAX_LINES = 2;
    /** While the map moves, wishes change quickly. Only what is wanted after this pause is asked for. */
    static final long SETTLE_MS = 250;
    static final long REFUSED_MS = 10 * 60000;
    static final long MISSING_MS = 30 * 60000;
    private static final long[] LINE_PAUSES = {5000, 15000, 30000, 60000, 120000, 300000};
    private static final int MANY = 1000;

    private enum Step { READING, NEEDED, LOADING, DONE, MISSING }

    private static final class Piece {
        Step step;
        long until;
    }

    private final Env env;
    private final Map<Long, Piece> pieces = new HashMap<>();
    private final long[] wanted;
    private int count;
    private boolean reading;
    private int loading;
    private int failures;
    private int refusals;
    private long lineUntil;
    private long refusedUntil;
    private long settledAt;
    private Cancel wake = Cancel.NONE;

    OnlineTiles(Env env, int most) {
        this.env = env;
        wanted = new long[most];
    }

    /** The pieces that are missing or old, most important first. Replaces the last wish. */
    void want(long[] keys, int n) {
        n = Math.min(n, wanted.length);
        boolean same = n == count;
        for (int i = 0; i < n; i++) {
            if (wanted[i] == keys[i]) continue;
            wanted[i] = keys[i];
            same = false;
        }
        count = n;
        if (!same && settledAt <= env.elapsed()) settledAt = env.elapsed() + SETTLE_MS;
        if (pieces.size() > MANY) forgetOthers();
        pump();
    }

    /** Nothing is visible any more. What is just loading comes to its end. */
    void stop() {
        count = 0;
        wake.cancel();
        wake = Cancel.NONE;
    }

    /** There is a new network: no reason to wait any longer, except when the server itself has asked for it. */
    void networkCame() {
        failures = 0;
        lineUntil = 0;
        pump();
    }

    /** The user has deleted the saved pieces or changed the switch. */
    void again() {
        pieces.values().removeIf(p -> p.step != Step.READING && p.step != Step.LOADING);
        networkCame();
    }

    int failures() {
        return failures;
    }

    private void forgetOthers() {
        Map<Long, Piece> keep = new HashMap<>();
        for (int i = 0; i < count; i++) {
            Piece p = pieces.get(wanted[i]);
            if (p != null) keep.put(wanted[i], p);
        }
        for (Map.Entry<Long, Piece> e : pieces.entrySet()) {
            Step s = e.getValue().step;
            if (s == Step.READING || s == Step.LOADING) keep.put(e.getKey(), e.getValue());
        }
        pieces.clear();
        pieces.putAll(keep);
    }

    private void pump() {
        wake.cancel();
        wake = Cancel.NONE;
        long now = env.elapsed();
        for (int i = 0; i < count && !reading; i++) {
            Piece p = pieces.get(wanted[i]);
            // The memory may have dropped a finished piece in the meantime.
            if (p == null || p.step == Step.DONE && !env.ready(wanted[i])) read(wanted[i]);
        }
        if (!env.on() || count == 0) return;
        long free = Math.max(settledAt, Math.max(lineUntil, refusedUntil));
        if (free > now) {
            if (needed(now)) wake = env.later(free - now, this::pump);
            return;
        }
        for (int i = 0; i < count && loading < Math.min(MAX_LINES, env.lines()); i++) {
            Piece p = pieces.get(wanted[i]);
            if (p != null && needs(p, now)) load(wanted[i], p);
        }
    }

    private boolean needed(long now) {
        for (int i = 0; i < count; i++) {
            Piece p = pieces.get(wanted[i]);
            if (p != null && needs(p, now)) return true;
        }
        return false;
    }

    private static boolean needs(Piece p, long now) {
        return p.step == Step.NEEDED || p.step == Step.MISSING && now >= p.until;
    }

    private void read(long key) {
        Piece p = new Piece();
        p.step = Step.READING;
        pieces.put(key, p);
        reading = true;
        env.read(key, found -> {
            reading = false;
            p.step = found == Disk.FRESH ? Step.DONE : Step.NEEDED;
            pump();
        });
    }

    private void load(long key, Piece p) {
        p.step = Step.LOADING;
        loading++;
        env.load(key, result -> {
            loading--;
            loaded(p, result);
            pump();
        });
    }

    private void loaded(Piece p, Net result) {
        long now = env.elapsed();
        switch (result) {
            case OK:
                p.step = Step.DONE;
                failures = 0;
                refusals = 0;
                break;
            case MISSING:
                p.step = Step.MISSING;
                p.until = now + MISSING_MS;
                break;
            case REFUSED:
                p.step = Step.NEEDED;
                // The second of two at the same time does not count again.
                if (now >= refusedUntil) refusals = Math.min(refusals + 1, 6);
                refusedUntil = now + REFUSED_MS * refusals;
                break;
            default:
                p.step = Step.NEEDED;
                if (now < lineUntil) break;
                lineUntil = now + LINE_PAUSES[Math.min(failures, LINE_PAUSES.length - 1)];
                failures++;
                break;
        }
    }
}
