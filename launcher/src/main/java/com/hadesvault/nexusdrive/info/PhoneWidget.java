/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.WidgetState;

/**
 * The way into the app of the player for CarPlay or Android Auto. Android does not let us show its picture here, so the card
 * is a drawing, and a tap anywhere opens the app. Android does not say whether a phone is connected: no player tells that in a
 * way that we know to be right. When notification access is given anyway, and this app plays something, its title stands in
 * place of the words, with the buttons for it above.
 */
final class PhoneWidget extends Panel implements PhoneCard.Buttons {
    /** The app as it was found. */
    private static final class Found {
        final ComponentName name;
        final CharSequence label;

        Found(ComponentName name, CharSequence label) {
            this.name = name;
            this.label = label;
        }
    }

    /** What the settings say; null before the first look. */
    private String chosen;
    private Found app;
    /** The last look has found no app. */
    private boolean none;
    private PhoneCard card;
    private MediaLink link;
    private Cancel loading = Cancel.NONE;
    private Retry again;

    @Override
    void created() {
        live(WidgetState.Status.WAITING, "looking");
    }

    @Override
    void start() {
        String now = core().settings().get(InfoKeys.PHONE_APP);
        if (!now.equals(chosen)) {
            app = null;
            none = false;
        }
        chosen = now;
        if (again == null) again = new Retry(core().exec()::later, 5000, 15000, 30000, 60000);
        again.reset();
        // The card stands from the first moment, so that nothing jumps.
        if (app != null) live(WidgetState.Status.OK, "shortcut");
        else if (none) live(WidgetState.Status.NEEDS_SETUP, code());
        else live(WidgetState.Status.WAITING, "looking");
        fill();
        look();
    }

    @Override
    void stop() {
        loading.cancel();
        if (again != null) again.cancel();
        endLink();
    }

    /** Also when the app is known already: it may have been removed or changed. */
    private void look() {
        PackageManager pm = core().app().getPackageManager();
        String wanted = chosen;
        loading.cancel();
        loading = core().exec().load(() -> find(pm, wanted), found -> host.guard(() -> {
            if (!visible) return;
            again.reset();
            boolean same = app != null && app.name.equals(found.name);
            app = found;
            none = false;
            state(WidgetState.Status.OK, "shortcut");
            fill();
            if (!same || link == null) follow();
        }).run(), e -> host.guard(() -> {
            // The app is there, only its name could not be read just now.
            if (!visible || app != null && !(e instanceof PackageManager.NameNotFoundException)) return;
            gone();
        }).run());
    }

    private static Found find(PackageManager pm, String chosen) throws PackageManager.NameNotFoundException {
        ComponentName name = chosen.isEmpty() ? PhoneRules.known(pm) : ComponentName.unflattenFromString(chosen);
        if (name == null) throw new PackageManager.NameNotFoundException();
        return new Found(name, pm.getActivityInfo(name, 0).loadLabel(pm));
    }

    private void gone() {
        endLink();
        app = null;
        none = true;
        state(WidgetState.Status.NEEDS_SETUP, code());
        fill();
        // Just being installed or updated: it may come.
        again.soon(host.guard(() -> {
            if (visible) look();
        }));
    }

    private String code() {
        return chosen.isEmpty() ? "no_app" : "app_missing";
    }

    @Override
    View content(Context c) {
        card = new PhoneCard(c, palette, this::art, this::tapped, this);
        fill();
        return card;
    }

    @Override
    public void destroy() {
        super.destroy();
        card = null;
        app = null;
    }

    private void tapped() {
        if (!visible) return;
        if (app != null) {
            if (!Launch.app(host.context(), app.name.flattenToString(), null)) gone();
        } else if (none) {
            host.openSettings(InfoModule.PHONE_SECTION);
        }
    }

    // What the app plays

    /** Without the access nothing is said and nothing is asked: the card works as well without it. */
    private void follow() {
        endLink();
        link = new MediaLink(core().app(), host, this::musicChanged, app.name.getPackageName());
        if (!link.start()) link = null;
        musicChanged();
    }

    private void endLink() {
        if (link != null) link.stop();
        link = null;
    }

    private void musicChanged() {
        if (visible) fill();
    }

    @Override
    public void previous() {
        if (link != null) link.previous();
    }

    @Override
    public void toggle() {
        if (link != null) link.toggle();
    }

    @Override
    public void next() {
        if (link != null) link.next();
    }

    /** Words for the present state. While there is music they belong to the song. */
    private void fill() {
        if (card == null) return;
        Context c = host.context();
        if (none) {
            card.words(c.getString(R.string.info_phone_choose_button), "",
                    c.getString(chosen.isEmpty() ? R.string.info_phone_choose : R.string.info_phone_missing));
            return;
        }
        String spoken = c.getString(R.string.info_phone_title) + (app == null ? "" : ", " + app.label);
        if (link != null && link.active()) {
            String song = link.title().isEmpty() ? c.getString(R.string.info_media_untitled) : link.title();
            card.music(song, link.artist(), spoken + ". " + song + ". " + link.artist(), link.playing());
        } else {
            card.words(c.getString(R.string.info_phone_carplay), c.getString(R.string.info_phone_android_auto), spoken);
        }
    }
}
