/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Retry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shares one receiver between all listeners. The receiver runs only while somebody listens.
 * Free of Android types. Main thread only.
 */
final class PositionHub implements PositionSource {
    /** The receiver and its surroundings. */
    interface Receiver {
        /** False when the player offers no GPS to apps. */
        boolean present();

        boolean permitted();

        boolean switchedOn();

        /** Starts the receiver. Returns false when Android refuses. */
        boolean start();

        void stop();

        long now();

        Cancel later(long delayMs, Runnable r);

        void fault(RuntimeException e);

        /** Nobody listens any more, so nothing is known about the position from now on. */
        void idle();
    }

    private static final class Entry {
        final Listener listener;
        boolean active = true;

        Entry(Listener listener) {
            this.listener = listener;
        }
    }

    private final Receiver receiver;
    /** Hears every state and fix, for the status light and the theme. */
    private final Consumer<State> onState;
    private final Consumer<Fix> onFix;
    private final SpeedFilter filter = new SpeedFilter();
    private final List<Entry> entries = new ArrayList<>();
    private State state = State.SEARCHING;
    private Fix last;
    private boolean running;
    private Cancel stale = Cancel.NONE;
    /** While the receiver cannot run: a permission given in the settings of Android is not told to us. */
    private final Retry again;
    private long accepted;
    private long rejected;

    PositionHub(Receiver receiver, Consumer<State> onState, Consumer<Fix> onFix) {
        this.receiver = receiver;
        this.again = new Retry(receiver::later, 5000, 10000, 30000, 60000);
        this.onState = onState;
        this.onFix = onFix;
        this.state = idleState();
    }

    @Override
    public Cancel listen(Listener listener) {
        Entry e = new Entry(listener);
        if (entries.isEmpty()) begin();
        entries.add(e);
        tell(e, () -> listener.onState(state));
        return () -> {
            if (!e.active) return;
            remove(e);
        };
    }

    @Override
    public Fix last() {
        return last;
    }

    @Override
    public State state() {
        return running || !entries.isEmpty() ? state : idleState();
    }

    @Override
    public void permissionChanged() {
        if (entries.isEmpty()) return;
        end();
        begin();
    }

    /** The user has switched location on or off in Android. */
    void switched(boolean on) {
        if (entries.isEmpty()) return;
        if (on) {
            if (running && state == State.SWITCHED_OFF) change(State.SEARCHING);
        } else {
            stale.cancel();
            change(State.SWITCHED_OFF);
        }
    }

    /** A raw position from the receiver; NaN for what it does not give, and 0 for an unknown clock time. */
    void raw(double lat, double lon, float speed, float bearing, float accuracy, long elapsedMs, long utcMs) {
        if (!running) return;
        long now = receiver.now();
        // A time in the future would make the speed look fresh for too long.
        Fix fix = filter.accept(lat, lon, speed, bearing, accuracy, Math.min(elapsedMs, now));
        if (fix == null || !fix.isFresh(now)) {
            rejected++;
            return;
        }
        accepted++;
        fix = fix.withTime(utcMs);
        Fix heard = fix;
        last = fix;
        stale.cancel();
        stale = receiver.later(Fix.STALE_MS - (now - fix.elapsedMs) + 1, () -> change(State.SEARCHING));
        change(State.FIXED);
        onFix.accept(fix);
        for (Entry e : entries.toArray(new Entry[0])) tell(e, () -> e.listener.onFix(heard));
    }

    boolean running() {
        return running;
    }

    int listeners() {
        return entries.size();
    }

    long accepted() {
        return accepted;
    }

    long rejected() {
        return rejected;
    }

    private void begin() {
        startReceiver();
        onState.accept(state);
    }

    private void startReceiver() {
        tryStart();
        if (!running) again.soon(this::startReceiver);
    }

    private void tryStart() {
        filter.reset();
        if (!receiver.present()) {
            change(State.NO_RECEIVER);
            return;
        }
        if (!receiver.permitted()) {
            change(State.NO_PERMISSION);
            return;
        }
        running = receiver.start();
        if (!running || !receiver.switchedOn()) {
            change(State.SWITCHED_OFF);
            return;
        }
        long now = receiver.now();
        if (last != null && last.isFresh(now)) {
            stale = receiver.later(Fix.STALE_MS - (now - last.elapsedMs) + 1, () -> change(State.SEARCHING));
            change(State.FIXED);
        } else {
            change(State.SEARCHING);
        }
    }

    private void end() {
        stale.cancel();
        stale = Cancel.NONE;
        again.reset();
        if (running) receiver.stop();
        running = false;
    }

    private void remove(Entry e) {
        e.active = false;
        entries.remove(e);
        if (!entries.isEmpty()) return;
        end();
        receiver.idle();
    }

    private void change(State next) {
        if (state == next) return;
        state = next;
        onState.accept(next);
        for (Entry e : entries.toArray(new Entry[0])) tell(e, () -> e.listener.onState(next));
    }

    /** A listener that fails is dropped, so that it cannot fail again each second or stop the others. */
    private void tell(Entry e, Runnable call) {
        if (!e.active) return;
        try {
            call.run();
        } catch (RuntimeException fault) {
            receiver.fault(fault);
            if (e.active) remove(e);
        }
    }

    private State idleState() {
        if (!receiver.present()) return State.NO_RECEIVER;
        if (!receiver.permitted()) return State.NO_PERMISSION;
        if (!receiver.switchedOn()) return State.SWITCHED_OFF;
        return last != null && last.isFresh(receiver.now()) ? State.FIXED : State.SEARCHING;
    }
}
