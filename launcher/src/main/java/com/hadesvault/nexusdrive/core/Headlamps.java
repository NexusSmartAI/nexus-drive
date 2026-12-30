/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;

/**
 * The headlamps, as some players write them into Android's settings, which any app may read. Android tells each change, so
 * nothing is asked again and again, and nothing at all while the look does not follow them. Which of the names is really the
 * lamp is not known; see {@link LampWatch}. It only reads. Main thread only.
 */
final class Headlamps implements ThemeControl.Lamps {
    /** The better one first. Seen on one player, whose values during use are not known yet. */
    private static final String[] NAMES = {"Headlamp", "Lamplet_state"};

    private final Context app;
    private final Settings settings;
    private final Exec exec;
    private final LampWatch[] watches = new LampWatch[NAMES.length];
    private ContentObserver observer;
    private Runnable changed;
    private Cancel later = Cancel.NONE;

    Headlamps(Context app, Settings settings, Exec exec) {
        this.app = app;
        this.settings = settings;
        this.exec = exec;
    }

    @Override
    public void follow(Runnable changed) {
        if (observer != null) return;
        this.changed = changed;
        for (int i = 0; i < NAMES.length; i++) watches[i] = new LampWatch(settings.get(CoreKeys.LAMPS.get(i)));
        observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean self) {
                if (observer == this) look();
            }
        };
        for (String name : NAMES) {
            app.getContentResolver().registerContentObserver(android.provider.Settings.System.getUriFor(name), false, observer);
        }
        read();
    }

    @Override
    public void leave() {
        if (observer == null) return;
        app.getContentResolver().unregisterContentObserver(observer);
        observer = null;
        later.cancel();
    }

    @Override
    public LampWatch.State now() {
        if (observer == null) return LampWatch.State.UNKNOWN;
        for (LampWatch w : watches) {
            if (w.now() != LampWatch.State.UNKNOWN) return w.now();
        }
        return LampWatch.State.UNKNOWN;
    }

    private void look() {
        LampWatch.State before = now();
        read();
        if (now() != before) changed.run();
    }

    private void read() {
        later.cancel();
        later = Cancel.NONE;
        long wait = 0;
        for (int i = 0; i < NAMES.length; i++) {
            long left = watches[i].see(value(app.getContentResolver(), NAMES[i]), Core.elapsed());
            settings.set(CoreKeys.LAMPS.get(i), watches[i].toString());
            if (left > 0) wait = wait == 0 ? left : Math.min(wait, left);
        }
        if (wait > 0) later = exec.later(wait, this::look);
    }

    /** Null when the player has no such setting, or when Android does not give it to apps. */
    private static String value(ContentResolver from, String name) {
        try {
            return android.provider.Settings.System.getString(from, name);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
