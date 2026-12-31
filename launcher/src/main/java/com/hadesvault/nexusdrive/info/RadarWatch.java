/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.app.Activity;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.HomeListener;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.radar.client.PanelWatch;
import com.hadesvault.radar.client.RadarContract;

/**
 * Hears the warnings of the built-in Radar also while its picture is not seen, and passes them to RadarNews. It holds a
 * connection only while Radar runs and home is seen, so it never starts Radar and keeps nothing alive behind another app.
 * While a page with the sound switch is open the connection may also stand beside a stopped Radar, because only Radar knows
 * and saves its sound; that starts its process, but no Radar. Main thread.
 */
public final class RadarWatch {
    /** What the rules want to have done. */
    interface Actions {
        /** @return false when Radar cannot be bound */
        boolean bind();

        void unbind();

        void sound(boolean on);
    }

    /** Radar repeats a warning and the watched sides each second. Without that it hangs, and nobody knows whether they still hold. */
    static final long SILENCE_MS = 3000;
    private static final RadarNews.Side[] SIDES = RadarNews.Side.values();

    private static RadarWatch one;

    private final Actions actions;
    private final Retry.Later timer;
    private final RadarNews news;
    private Cancel silence = Cancel.NONE;
    /** The same for the watched sides. */
    private Cancel blind = Cancel.NONE;
    private boolean runs;
    private boolean home;
    private boolean page;
    private boolean bound;
    private boolean connected;
    /** What the user has asked of the sound without a connection; null for nothing. */
    private Boolean wish;

    RadarWatch(Actions actions, Retry.Later timer, RadarNews news) {
        this.actions = actions;
        this.timer = timer;
        this.news = news;
        news.onAskSound(this::ask);
    }

    /** The process of Radar may have ended while the page with the switch is open. Then a tap brings the connection back. */
    private boolean ask(boolean on) {
        if (connected) {
            actions.sound(on);
            return true;
        }
        if (!page) return false;
        wish = on;
        update();
        if (!bound) wish = null;
        return bound;
    }

    /** Once in each process of the home screen. */
    static RadarWatch begin(Core core) {
        Doing d = new Doing();
        RadarWatch w = new RadarWatch(d, core.exec()::later, core.radarNews());
        d.link = new PanelWatch(core.app(), w.new Heard());
        core.registry().home(new HomeListener() {
            @Override
            public void shown(Activity a) {
                w.home(true);
            }

            @Override
            public void hidden(Activity a) {
                w.home(false);
            }
        });
        one = w;
        return w;
    }

    /** A page with the sound switch is open, or not any more. */
    static void pageOpen(boolean open) {
        if (one != null) one.page(open);
    }

    /** From RadarKeeper: the service of Radar runs, or it has ended. */
    void runs(boolean on) {
        runs = on;
        update();
    }

    void home(boolean seen) {
        home = seen;
        update();
    }

    void page(boolean open) {
        page = open;
        if (!open) wish = null;
        update();
    }

    private void update() {
        boolean wanted = page || runs && home;
        if (wanted && !bound) {
            bound = actions.bind();
        } else if (!wanted && bound) {
            bound = false;
            connected = false;
            actions.unbind();
        }
        tell();
    }

    private void tell() {
        boolean on = connected && runs;
        if (!on) {
            silence.cancel();
            blind.cancel();
        }
        news.watching(on);
    }

    void onConnected() {
        connected = true;
        if (wish != null) actions.sound(wish);
        wish = null;
        tell();
    }

    /** It is bound again when Radar runs again or the page comes back, not at once: that would start an ended process. */
    void onEnded() {
        bound = false;
        connected = false;
        wish = null;
        tell();
    }

    void onWarning(int side, int level, String text) {
        if (!connected || !runs) return;
        silence.cancel();
        news.warning(side >= 0 && side < SIDES.length ? SIDES[side] : RadarNews.Side.UNKNOWN, level, text);
        if (level == RadarContract.LEVEL_NONE) return;
        silence = timer.later(SILENCE_MS, () -> news.warning(RadarNews.Side.UNKNOWN, RadarContract.LEVEL_NONE, ""));
    }

    void onWatched(int front, int rear, int left, int right) {
        if (!connected || !runs) return;
        blind.cancel();
        Views v = Views.of(front, rear, left, right);
        news.views(v);
        if (!v.unknown()) blind = timer.later(SILENCE_MS, () -> news.views(Views.UNKNOWN));
    }

    /** It stays known without a connection, because Radar keeps it as a setting. */
    void onSound(boolean on) {
        if (connected) news.soundIs(on);
    }

    private final class Heard implements PanelWatch.Listener {
        @Override
        public void onConnected() {
            RadarWatch.this.onConnected();
        }

        @Override
        public void onEnded() {
            RadarWatch.this.onEnded();
        }

        @Override
        public void onWarning(int side, int level, String text) {
            RadarWatch.this.onWarning(side, level, text);
        }

        @Override
        public void onSound(boolean on) {
            RadarWatch.this.onSound(on);
        }

        @Override
        public void onWatched(int front, int rear, int left, int right) {
            RadarWatch.this.onWatched(front, rear, left, right);
        }
    }

    private static final class Doing implements Actions {
        PanelWatch link;

        @Override
        public boolean bind() {
            return link.bind();
        }

        @Override
        public void unbind() {
            link.unbind();
        }

        @Override
        public void sound(boolean on) {
            link.sound(on);
        }
    }
}
