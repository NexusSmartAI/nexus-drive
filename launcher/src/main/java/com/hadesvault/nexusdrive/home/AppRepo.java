/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Listeners;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** The installed apps, kept up to date by Android's own package events. Main thread only. */
final class AppRepo {
    enum State { LOADING, READY, FAILED }

    /** An app update sends several events; one reload is enough. */
    private static final long SETTLE_MS = 400;
    private static AppRepo instance;

    private final Core core;
    private final Listeners listeners = new Listeners();
    private List<AppEntry> apps = Collections.emptyList();
    private State state = State.LOADING;
    private boolean started;
    private Cancel waiting = Cancel.NONE;
    private Cancel loading = Cancel.NONE;

    private AppRepo(Core core) {
        this.core = core;
    }

    static AppRepo get(Core core) {
        if (instance == null) instance = new AppRepo(core);
        return instance;
    }

    /** Reads the apps the first time; later calls only try again after a fault. */
    void start() {
        if (!started) {
            started = true;
            watch();
            reload();
        } else if (state == State.FAILED) {
            reload();
        }
    }

    /** All apps, sorted by name. Empty until they are read. */
    List<AppEntry> apps() {
        return apps;
    }

    State state() {
        return state;
    }

    /** The app with this component name, or null. */
    AppEntry find(String component) {
        for (AppEntry a : apps) {
            if (a.component.equals(component)) return a;
        }
        return null;
    }

    Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    void reload() {
        waiting.cancel();
        loading.cancel();
        if (state == State.FAILED) state = State.LOADING;
        loading = core.exec().load(() -> read(core.app()), list -> {
            apps = list;
            state = State.READY;
            listeners.fire();
        }, e -> {
            core.report("app_list", e);
            if (state != State.READY) state = State.FAILED;
            listeners.fire();
        });
    }

    private void watch() {
        LauncherApps service = (LauncherApps) core.app().getSystemService(Context.LAUNCHER_APPS_SERVICE);
        if (service == null) return;
        try {
            service.registerCallback(new Changes(), new Handler(Looper.getMainLooper()));
        } catch (RuntimeException e) {
            core.report("app_events", e);
        }
    }

    private void changed(String packageName) {
        AppIcons.forget(packageName);
        waiting.cancel();
        waiting = core.exec().later(SETTLE_MS, this::reload);
    }

    private static List<AppEntry> read(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<AppEntry> out = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            ActivityInfo a = r.activityInfo;
            if (a == null || a.packageName == null || a.name == null) continue;
            // Our own icon for the home screen is of use only in other home apps.
            if (a.name.equals(HomeIconActivity.class.getName())) continue;
            boolean system = (a.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            out.add(new AppEntry(new ComponentName(a.packageName, a.name).flattenToString(), a.packageName,
                    label(r, pm), system));
        }
        return AppSearch.sorted(out, Locale.getDefault());
    }

    /** A damaged app must not empty the whole list. */
    private static CharSequence label(ResolveInfo r, PackageManager pm) {
        try {
            return r.loadLabel(pm);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private final class Changes extends LauncherApps.Callback {
        @Override
        public void onPackageRemoved(String packageName, UserHandle user) {
            changed(packageName);
        }

        @Override
        public void onPackageAdded(String packageName, UserHandle user) {
            changed(packageName);
        }

        @Override
        public void onPackageChanged(String packageName, UserHandle user) {
            changed(packageName);
        }

        @Override
        public void onPackagesAvailable(String[] packageNames, UserHandle user, boolean replacing) {
            for (String p : packageNames) changed(p);
        }

        @Override
        public void onPackagesUnavailable(String[] packageNames, UserHandle user, boolean replacing) {
            for (String p : packageNames) changed(p);
        }
    }
}
