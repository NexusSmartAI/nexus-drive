/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;

import java.util.function.Consumer;

/**
 * Decides when the weather is loaded: only while the widget is visible, at most every 30 minutes, with growing pauses
 * after a failure. Free of Android types. Main thread only.
 */
final class WeatherFeed {
    static final long REFRESH_MS = 30 * 60000L;
    /** While visible: the age on the screen changes, and it may be time to refresh. */
    static final long TICK_MS = 60000;
    /** How long to wait for a position before the place of the last report is used. */
    static final long PLACE_WAIT_MS = 20000;
    private static final long TAP_PAUSE_MS = 10000;
    /**
     * After a request that was given up because the widget was hidden.
     * It may still hold its connection for a while.
     */
    static final long GIVEN_UP_PAUSE_MS = 15000;

    /** What is missing, for the message when there is nothing to show. */
    enum Need { NOTHING, LOADING, POSITION, PERMISSION, LOCATION_OFF, NO_GPS, NETWORK, SERVER }

    interface Env {
        long wallMs();

        long elapsedMs();

        boolean online();

        Cancel later(long delayMs, Runnable r);

        PositionSource position();

        /** Reads the cache file; gives null when there is none. */
        Cancel load(Consumer<WeatherStored> done);

        /** Loads a report and writes the cache file. */
        Cancel fetch(double lat, double lon, Consumer<WeatherStored> done, Runnable failed);
    }

    private final Env env;
    private Runnable changed;
    private WeatherStored stored;
    private boolean loaded;
    private Need need = Need.LOADING;
    private long successAt = -1;
    private long attemptAt = -1;
    private int failures;
    private Cancel work = Cancel.NONE;
    private Cancel tick = Cancel.NONE;
    private Cancel place = Cancel.NONE;
    private Cancel placeWait = Cancel.NONE;
    private boolean busy;
    private boolean givenUp;
    /** A network has come while a request was running, perhaps over the old one. */
    private boolean cameMeanwhile;

    WeatherFeed(Env env) {
        this.env = env;
    }

    void start(Runnable changed) {
        this.changed = changed;
        if (loaded) {
            tick();
            return;
        }
        need = Need.LOADING;
        work = env.load(s -> {
            loaded = true;
            stored = s;
            tick();
        });
    }

    void stop() {
        changed = null;
        work.cancel();
        tick.cancel();
        endPlace();
        if (busy) {
            // Stopped by us, not refused by the server: it counts as no failure, but going in and out of home
            // must not start one request after the other.
            busy = false;
            givenUp = true;
        }
    }

    /** A tap by the user: try now if the report is old, without the long pause after failures. */
    void refresh() {
        if (changed == null || !loaded || busy) return;
        if (attemptAt >= 0 && env.elapsedMs() - attemptAt < TAP_PAUSE_MS) return;
        if (old()) begin();
    }

    /** There is a new network: no long pause any more. Only a request of a moment ago is not repeated at once. */
    void networkCame() {
        if (changed == null || !loaded) return;
        if (busy) {
            cameMeanwhile = true;
            return;
        }
        failures = 0;
        givenUp = attemptAt >= 0;
        tick();
    }

    /** What can be shown now, or null. */
    WeatherMoment moment() {
        return WeatherMoment.of(stored, env.wallMs(), env.elapsedMs());
    }

    WeatherStored stored() {
        return stored;
    }

    Need need() {
        return need;
    }

    int failures() {
        return failures;
    }

    boolean busy() {
        return busy;
    }

    /** Pause after so many failures in a row: 0, 2, 4, 8, 16, then 30 minutes. */
    static long pause(int failures) {
        return failures <= 0 ? 0 : failures > 4 ? REFRESH_MS : 60000L << failures;
    }

    private void tick() {
        tick.cancel();
        long pause = givenUp ? Math.max(GIVEN_UP_PAUSE_MS, pause(failures)) : pause(failures);
        long left = attemptAt < 0 ? 0 : attemptAt + pause - env.elapsedMs();
        tick = env.later(left > 0 ? Math.min(left, TICK_MS) : TICK_MS, this::tick);
        if (!busy && left <= 0 && old()) begin();
        else tell();
    }

    private boolean old() {
        if (successAt >= 0 && env.elapsedMs() - successAt < REFRESH_MS) return false;
        if (stored == null) return true;
        long age = stored.age(env.wallMs(), env.elapsedMs());
        return age < 0 || age >= REFRESH_MS;
    }

    private void begin() {
        if (!env.online()) {
            need = Need.NETWORK;
            tell();
            return;
        }
        Fix fix = env.position().last();
        if (fix != null) {
            fetch(fix.latitude, fix.longitude);
            return;
        }
        if (place != Cancel.NONE) {
            tell();
            return;
        }
        need = Need.POSITION;
        if (stored != null) placeWait = env.later(PLACE_WAIT_MS, this::useOldPlace);
        PlaceListener listener = new PlaceListener();
        Cancel c = env.position().listen(listener);
        // The first answer comes at once and may have ended everything.
        if (listener.done || changed == null) c.cancel();
        else place = c;
        tell();
    }

    private final class PlaceListener implements PositionSource.Listener {
        boolean done;

        @Override
        public void onFix(Fix fix) {
            if (done) return;
            done = true;
            endPlace();
            fetch(fix.latitude, fix.longitude);
        }

        @Override
        public void onState(PositionSource.State state) {
            if (done) return;
            Need before = need;
            need = missing(state);
            if (before != need) tell();
        }
    }

    private static Need missing(PositionSource.State state) {
        switch (state) {
            case NO_RECEIVER:
                return Need.NO_GPS;
            case NO_PERMISSION:
                return Need.PERMISSION;
            case SWITCHED_OFF:
                return Need.LOCATION_OFF;
            default:
                return Need.POSITION;
        }
    }

    private void useOldPlace() {
        if (busy || stored == null) return;
        endPlace();
        fetch(stored.latitude, stored.longitude);
    }

    private void fetch(double lat, double lon) {
        endPlace();
        busy = true;
        givenUp = false;
        cameMeanwhile = false;
        need = Need.LOADING;
        attemptAt = env.elapsedMs();
        work = env.fetch(lat, lon, s -> {
            busy = false;
            failures = 0;
            stored = s;
            successAt = env.elapsedMs();
            need = Need.NOTHING;
            tell();
        }, () -> {
            busy = false;
            if (cameMeanwhile) {
                // It says nothing about the new network.
                need = Need.LOADING;
                networkCame();
                return;
            }
            failures++;
            need = Need.SERVER;
            tell();
        });
        tell();
    }

    private void endPlace() {
        place.cancel();
        place = Cancel.NONE;
        placeWait.cancel();
        placeWait = Cancel.NONE;
    }

    private void tell() {
        if (changed != null) changed.run();
    }
}
