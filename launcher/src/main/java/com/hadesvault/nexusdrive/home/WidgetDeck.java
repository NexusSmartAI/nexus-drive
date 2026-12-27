package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetRunner;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Owns the widgets of the home screen. Creates them one at a time, so that touch works in between,
 * shows only those that can be seen, and replaces a broken one by a message.
 */
final class WidgetDeck {
    private final HomeActivity activity;
    private final Core core;
    private WidgetCard large;
    private List<WidgetCard> small = Collections.emptyList();
    private boolean ready;
    private boolean started;
    private boolean covered;
    private Cancel next = Cancel.NONE;

    WidgetDeck(HomeActivity activity, Core core) {
        this.activity = activity;
        this.core = core;
    }

    WidgetCard large() {
        return large;
    }

    List<WidgetCard> small() {
        return small;
    }

    boolean isEmpty() {
        return large == null && small.isEmpty();
    }

    /** Reads the settings and keeps every card that stays as it is. New cards are empty until their turn comes. */
    void sync(Palette p) {
        WidgetChoice choice = WidgetChoice.of(core.settings(), core.registry().widgets());
        List<WidgetCard> old = all();
        List<WidgetCard> cards = new ArrayList<>();
        for (WidgetSpec s : choice.small) cards.add(card(old, s, false, p));
        large = choice.large == null ? null : card(old, choice.large, true, p);
        small = cards;
        List<WidgetCard> now = all();
        for (WidgetCard c : old) {
            if (!now.contains(c)) drop(c);
        }
        update();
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
                c.failed(() -> again(c));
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
        next.cancel();
        for (WidgetCard c : all()) drop(c);
        large = null;
        small = Collections.emptyList();
    }

    private void update() {
        boolean active = started && !covered;
        for (WidgetCard c : all()) {
            if (c.runner == null) continue;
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

    /** The next card without a widget: first the small ones' leader (normally speed), then the large one. */
    private WidgetCard waiting() {
        if (!small.isEmpty() && needsWidget(small.get(0))) return small.get(0);
        if (large != null && needsWidget(large)) return large;
        for (WidgetCard c : small) {
            if (needsWidget(c)) return c;
        }
        return null;
    }

    private static boolean needsWidget(WidgetCard c) {
        return c.runner == null && !c.broken && c.onScreen;
    }

    private void create(WidgetCard c) {
        c.runner = core.registry().runner(c.spec);
        View v = c.runner.create(new Host(c, c.runner));
        if (v != null && v.getParent() == null) c.content(v);
        else broken(c);
    }

    private void broken(WidgetCard c) {
        release(c);
        c.failed(() -> again(c));
    }

    private void again(WidgetCard c) {
        c.broken = false;
        c.placeholder();
        update();
    }

    private void drop(WidgetCard c) {
        release(c);
        c.removeAllViews();
    }

    private static void release(WidgetCard c) {
        if (c.runner != null) c.runner.destroy();
        c.runner = null;
    }

    private WidgetCard card(List<WidgetCard> old, WidgetSpec spec, boolean isLarge, Palette p) {
        for (WidgetCard c : old) {
            if (c.spec == spec && c.large == isLarge) return c;
        }
        return new WidgetCard(activity, p, spec, isLarge, this::viewFault);
    }

    private void viewFault(WidgetCard c, Throwable e) {
        if (c.runner == null) return;
        c.runner.fail(e);
        broken(c);
    }

    private List<WidgetCard> all() {
        List<WidgetCard> out = new ArrayList<>(small);
        if (large != null) out.add(large);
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
        public boolean large() {
            return card.large;
        }

        @Override
        public void keepBars(boolean on) {
            activity.keepBars(on);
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
