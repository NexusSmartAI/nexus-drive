/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Settings;

import java.util.ArrayList;
import java.util.List;

/** What a long press on an app offers. */
final class AppMenu {
    private final Activity activity;
    private final Core core;
    private final AppRepo repo;
    /** The dock or the hidden apps have changed. */
    private final Runnable changed;

    AppMenu(Activity activity, Core core, Runnable changed) {
        this.activity = activity;
        this.core = core;
        this.repo = AppRepo.get(core);
        this.changed = changed;
    }

    void open(AppEntry app) {
        if (!Launch.app(activity, app.component, null)) tell(R.string.home_open_failed);
    }

    void show(AppEntry app, boolean fromDock) {
        Settings settings = core.settings();
        Palette p = core.theme().palette();
        List<AppEntry> dock = Favourites.current(settings, repo.apps());
        int at = Favourites.components(dock).indexOf(app.component);
        Sheet s = new Sheet(activity, p, app.label);
        s.action(R.drawable.home_open, text(R.string.home_open), () -> open(app));
        if (fromDock && at > 0) {
            s.action(R.drawable.home_up, text(R.string.home_move_earlier), () -> move(app, -1));
        }
        if (fromDock && at >= 0 && at < dock.size() - 1) {
            s.action(R.drawable.home_down, text(R.string.home_move_later), () -> move(app, 1));
        }
        if (at >= 0) {
            s.action(R.drawable.home_remove, text(R.string.home_dock_remove), () -> {
                Favourites.remove(settings, repo.apps(), app.component);
                changed.run();
            });
        } else {
            s.action(R.drawable.home_add, text(R.string.home_dock_add), () -> {
                if (!Favourites.add(settings, repo.apps(), app.component)) tell(R.string.home_dock_full);
                changed.run();
            });
        }
        if (!fromDock) s.action(R.drawable.home_hide, text(R.string.home_hide_app), () -> hide(app));
        s.action(R.drawable.home_info, text(R.string.home_app_info),
                () -> HomeApps.openAppInfo(activity, app.packageName));
        if (!app.system && !app.packageName.equals(activity.getPackageName())) {
            s.action(R.drawable.home_delete, text(R.string.home_uninstall), () -> uninstall(app));
        }
        s.show();
    }

    private void move(AppEntry app, int step) {
        Favourites.move(core.settings(), repo.apps(), app.component, step);
        changed.run();
    }

    private void hide(AppEntry app) {
        List<String> hidden = new ArrayList<>(core.settings().get(HomeKeys.HIDDEN));
        if (!hidden.contains(app.component)) hidden.add(app.component);
        core.settings().set(HomeKeys.HIDDEN, hidden);
        tell(R.string.home_hidden_hint);
        changed.run();
    }

    /** Android shows its own question first. */
    private void uninstall(AppEntry app) {
        Intent i = new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null));
        if (!Launch.start(activity, i)) tell(R.string.home_not_available);
    }

    private String text(int res) {
        return activity.getString(res);
    }

    private void tell(int res) {
        Toast.makeText(activity, res, Toast.LENGTH_LONG).show();
    }
}
