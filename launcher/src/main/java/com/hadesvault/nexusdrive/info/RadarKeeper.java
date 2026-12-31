/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.radar.outside.RadarService;
import com.hadesvault.radar.outside.StartReceiver;

import java.util.function.LongSupplier;

/**
 * Brings the built-in Radar back, also while another app is in front. It lives as long as the process of the home screen and
 * does not depend on the card, which can speak to Radar only while it is seen. Many players end all apps with the engine; at
 * the next start home is made anew, but a map or phone app may cover it at once. So each new process asks for Radar one time.
 * After that Android tells when the process of Radar ends; nothing is looked at again and again. Radar itself decides whether
 * it may go on: a stop by the owner stays a stop, and too many ends are the end (StartOnce in radar-host). Main thread.
 */
public final class RadarKeeper {
    /** What the rules want to have done. */
    interface Actions {
        /** Hears of the service of Radar without starting it. */
        void bind();

        void unbind();

        /** The separate app NexusRadar is not there. Else it is the one Radar, and our process is not even started. */
        boolean ours();

        /** The start with the car, if the owner has allowed it and this start of the car has not used it up yet. */
        void ask();

        /** Radar goes on after its process has ended. @return false when Android does not allow it now */
        boolean again();

        /** The service of Radar runs now, or not any more. */
        default void runs(boolean on) {
        }
    }

    /** The first picture of home, and perhaps the card, come first. */
    static final long ASK_MS = 2000;
    /** Android mostly starts Radar again itself after a second. After the last try only home or a tap helps. */
    static final long[] PAUSES_MS = {3000, 6000, 12_000, 30_000, 60_000};
    /** After such a time without an end the next one counts as the first. */
    static final long STEADY_MS = 10 * 60_000;

    private final Actions actions;
    private final Retry.Later timer;
    private final LongSupplier clock;
    private Cancel waiting = Cancel.NONE;
    private boolean runs;
    private long since;
    private int tries;

    RadarKeeper(Actions actions, Retry.Later timer, LongSupplier clock) {
        this.actions = actions;
        this.timer = timer;
        this.clock = clock;
    }

    /** Once in each process of the home screen, whatever has started it. */
    public static void begin(Core core) {
        Doing d = new Doing(core.app(), RadarWatch.begin(core));
        d.keeper = new RadarKeeper(d, core.exec()::later, Core::elapsed);
        d.keeper.begin();
    }

    void begin() {
        actions.bind();
        waiting = timer.later(ASK_MS, () -> {
            if (!runs && actions.ours()) actions.ask();
        });
    }

    void onRuns() {
        waiting.cancel();
        runs = true;
        since = clock.getAsLong();
        actions.runs(true);
    }

    /** The process of Radar has ended while Radar ran. */
    void onEnded() {
        if (runs && clock.getAsLong() - since >= STEADY_MS) tries = 0;
        runs = false;
        actions.runs(false);
        next();
    }

    private void next() {
        waiting.cancel();
        if (tries >= PAUSES_MS.length) return;
        waiting = timer.later(PAUSES_MS[tries++], () -> {
            if (runs || !actions.ours()) return;
            if (actions.again()) next();
            else actions.ask(); // Radar can still show its notification to tap.
        });
    }

    /** Radar was stopped in the proper way, by the owner or because it cannot go on. This connection hears no more. */
    void onStopped() {
        waiting.cancel();
        runs = false;
        actions.runs(false);
        actions.unbind();
        actions.bind();
    }

    private static final class Doing implements Actions, ServiceConnection {
        private final Context app;
        private final RadarWatch watch;
        private RadarKeeper keeper;

        Doing(Context app, RadarWatch watch) {
            this.app = app;
            this.watch = watch;
        }

        @Override
        public void runs(boolean on) {
            watch.runs(on);
        }

        @Override
        public void bind() {
            // Without BIND_AUTO_CREATE: it starts no Radar, keeps none alive, and lifts nobody's priority.
            app.bindService(new Intent(app, RadarService.class), this, Context.BIND_WAIVE_PRIORITY);
        }

        @Override
        public void unbind() {
            app.unbindService(this);
        }

        @Override
        public boolean ours() {
            return RadarProcess.otherRadar(app) == null;
        }

        @Override
        public void ask() {
            StartReceiver.ask(app);
        }

        @Override
        public boolean again() {
            return RadarService.again(app);
        }

        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            keeper.onRuns();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            keeper.onEnded();
        }

        /** After onServiceDisconnected() when the service was stopped; not when only its process has ended. */
        @Override
        public void onBindingDied(ComponentName name) {
            keeper.onStopped();
        }
    }
}
