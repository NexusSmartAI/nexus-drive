/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetRunner;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Owns the widgets of the home screen. Creates them one at a time, so that touch works in between,
 * shows only those that can be seen, and replaces a broken one by a message. A broken one starts again by itself some
 * times, with growing pauses.
 */
final class WidgetDeck {
    private final HomeActivity activity;
    private final Core core;
    private Map<Place, List<WidgetCard>> cards = new EnumMap<>(Place.class);
    private boolean ready;
    private boolean started;
    private boolean covered;
    /** The screen ends, so what its cards leave behind needs no new picture. */
    private boolean ended;
    private Cancel next = Cancel.NONE;
    /** The cards with a window of another app above them. */
    private final Set<WidgetCard> keepBars = new HashSet<>();

    WidgetDeck(HomeActivity activity, Core core) {
        this.activity = activity;
        this.core = core;
    }

    /** The cards at their places; more than one are pages. The map does not change afterwards. */
    Map<Place, List<WidgetCard>> cards() {
        return cards;
    }

    /** Reads the settings and keeps every card that stays as it is. New cards are empty until their turn comes. */
    void sync(Palette p) {
        Map<Place, List<WidgetCard>> now = new EnumMap<>(Place.class);
        List<WidgetCard> gone = all();
        for (Map.Entry<Place, List<WidgetSpec>> e : WidgetChoice.of(core.settings(), core.registry().widgets()).entrySet()) {
            List<WidgetCard> here = new ArrayList<>();
            for (WidgetSpec spec : e.getValue()) {
                WidgetCard c = card(spec);
                here.add(c != null ? c : new WidgetCard(activity, p, spec, this::viewFault));
            }
            gone.removeAll(here);
            now.put(e.getKey(), here);
        }
        for (WidgetCard c : gone) drop(c);
        cards = now;
        update();
    }

    private WidgetCard card(WidgetSpec spec) {
        for (WidgetCard c : all()) {
            if (c.spec == spec) return c;
        }
        return null;
    }

    /** The first frame has been drawn: widgets may be created from now on. */
    void ready() {
        ready = true;
        update();
    }

    void started(boolean on) {
        started = on;
        update();
    }

    /** While the drawer covers the widgets they rest. */
    void covered(boolean on) {
        covered = on;
        update();
    }

    void onScreen(WidgetCard card, boolean on) {
        if (card.onScreen == on) return;
        card.onScreen = on;
        update();
    }

    void theme(Palette p) {
        for (WidgetCard c : all()) {
            c.palette(p);
            if (c.runner != null) {
                c.runner.theme(p);
            } else if (c.broken) {
                c.failed(() -> tryAgain(c));
            } else {
                c.placeholder();
            }
        }
        check();
    }

    /** After an answer to a permission question every widget looks at its needs again. */
    void showAgain() {
        for (WidgetCard c : all()) {
            if (c.runner != null) c.runner.hide();
        }
        update();
    }

    /** Finds widgets that failed since the last look. */
    void check() {
        for (WidgetCard c : all()) {
            if (c.runner != null && c.runner.failed()) broken(c);
        }
    }

    void destroy() {
        ended = true;
        next.cancel();
        for (WidgetCard c : all()) drop(c);
        cards = new EnumMap<>(Place.class);
    }

    private void update() {
        boolean active = started && !covered;
        for (WidgetCard c : all()) {
            if (c.runner == null) {
                restartLater(c);
                continue;
            }
            if (active && c.onScreen) c.runner.show();
            else c.runner.hide();
        }
        check();
        next.cancel();
        next = Cancel.NONE;
        if (ready && active && waiting() != null) next = core.exec().main(this::createNext);
    }

    private void createNext() {
        WidgetCard c = waiting();
        if (c != null) create(c);
        update();
    }

    /** The next card without a widget: first speed and the big place, then the others, and last the phone. Any other hidden page waits until it is seen. */
    private WidgetCard waiting() {
        for (Place p : new Place[]{Place.SPEED, Place.BIG}) {
            for (WidgetCard c : cards.getOrDefault(p, Collections.emptyList())) {
                if (needsWidget(c)) return c;
            }
        }
        for (WidgetCard c : all()) {
            if (needsWidget(c)) return c;
        }
        return phoneBehind();
    }

    /** The phone while the other page of its tile is seen, so that the first swipe brings a finished card. It rests until then. */
    private WidgetCard phoneBehind() {
        WidgetCard phone = null;
        boolean seen = false;
        for (WidgetCard c : cards.getOrDefault(Place.SIDE, Collections.emptyList())) {
            if (c.spec.id.equals(WidgetSpec.PHONE)) phone = c;
            seen |= c.onScreen;
        }
        return seen && phone != null && phone.runner == null && !phone.broken ? phone : null;
    }

    private static boolean needsWidget(WidgetCard c) {
        return c.runner == null && !c.broken && c.onScreen;
    }

    private void create(WidgetCard c) {
        c.startedAt = Core.elapsed();
        c.runner = core.registry().runner(c.spec);
        View v = c.runner.create(new Host(c, c.runner));
        if (v != null && v.getParent() == null) c.content(v);
        else broken(c);
    }

    private void broken(WidgetCard c) {
        c.faults = RestartRules.count(c.faults, Core.elapsed() - c.startedAt);
        release(c);
        c.failed(() -> tryAgain(c));
        restartLater(c);
    }

    /** Waits only while the card can be seen. */
    private void restartLater(WidgetCard c) {
        boolean wait = c.broken && started && !covered && c.onScreen;
        long pause = RestartRules.pause(c.faults);
        if (!wait || pause < 0) {
            c.restart.cancel();
            c.restart = Cancel.NONE;
        } else if (c.restart == Cancel.NONE) {
            c.restart = core.exec().later(pause, () -> again(c));
        }
    }

    /** By the user: earlier faults do not count any more. */
    private void tryAgain(WidgetCard c) {
        c.faults = 0;
        again(c);
    }

    private void again(WidgetCard c) {
        c.restart.cancel();
        c.restart = Cancel.NONE;
        c.broken = false;
        c.placeholder();
        update();
    }

    private void drop(WidgetCard c) {
        c.restart.cancel();
        c.restart = Cancel.NONE;
        release(c);
        c.removeAllViews();
    }

    private void release(WidgetCard c) {
        if (c.runner != null) c.runner.destroy();
        c.runner = null;
        if (c.still != null) {
            c.still = null;
            if (!ended) activity.stillChanged(c);
        }
        keepBars(c, false);
    }

    private void viewFault(WidgetCard c, Throwable e) {
        if (c.runner == null) return;
        c.runner.fail(e);
        broken(c);
    }

    private void keepBars(WidgetCard c, boolean on) {
        if (on) keepBars.add(c);
        else keepBars.remove(c);
        activity.keepBars(!keepBars.isEmpty());
    }

    /** A copy, because a broken widget may change the cards. */
    private List<WidgetCard> all() {
        List<WidgetCard> out = new ArrayList<>();
        for (List<WidgetCard> here : cards.values()) out.addAll(here);
        return out;
    }

    private final class Host implements WidgetHost {
        private final WidgetCard card;
        private final WidgetRunner runner;

        Host(WidgetCard card, WidgetRunner runner) {
            this.card = card;
            this.runner = runner;
        }

        /** The widget ends at once; its card changes a moment later, because we may be in the middle of a view. */
        @Override
        public void failed(Throwable fault) {
            runner.fail(fault);
            core.exec().main(WidgetDeck.this::check);
        }

        @Override
        public Context context() {
            return activity;
        }

        @Override
        public Core core() {
            return core;
        }

        @Override
        public Palette palette() {
            return core.theme().palette();
        }

        @Override
        public void still(Still part) {
            // The same drawing again is no reason for a new picture.
            if (card.runner != runner || Objects.equals(part, card.still)) return;
            card.still = part;
            if (!ended) activity.stillChanged(card);
        }

        @Override
        public void keepBars(boolean on) {
            WidgetDeck.this.keepBars(card, on && card.runner == runner);
        }

        @Override
        public boolean keepsPlace() {
            return activity.keepsPlace();
        }

        @Override
        public boolean homeVisible() {
            return started;
        }

        @Override
        public boolean untouchedSince(long elapsed) {
            return activity.untouchedSince(elapsed);
        }

        @Override
        public void openSettings(String sectionId) {
            SettingsActivity.open(activity, sectionId);
        }

        @Override
        public void requestPermissions(String... permissions) {
            activity.ask(permissions);
        }

        @Override
        public boolean start(Intent intent) {
            return Launch.start(activity, intent);
        }

        @Override
        public boolean startAndReturn(Intent intent) {
            return activity.startAndReturn(intent);
        }
    }
}
