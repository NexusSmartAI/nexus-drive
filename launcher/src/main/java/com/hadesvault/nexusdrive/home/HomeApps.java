/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The ways out of this launcher: the factory home app, Android's settings, and the choice of the home app. */
final class HomeApps {
    private HomeApps() {
    }

    static void openAndroidSettings(Activity a) {
        if (!Launch.start(a, new Intent(android.provider.Settings.ACTION_SETTINGS))) tell(a, R.string.home_not_available);
    }

    /** Android's own page on which the user chooses the home app. */
    static void openHomeChoice(Activity a) {
        if (!Launch.start(a, new Intent(android.provider.Settings.ACTION_HOME_SETTINGS))) openAndroidSettings(a);
    }

    /**
     * The last step of the set-up. Android's own page needs one tap there. Without that page Android's question which home app
     * to use, which comes only while none is fixed, and needs two.
     *
     * @return false when this player has neither
     */
    static boolean askForHome(Activity a) {
        if (Launch.start(a, new Intent(android.provider.Settings.ACTION_HOME_SETTINGS))) {
            tell(a, R.string.home_choose_hint);
            return true;
        }
        ResolveInfo r = a.getPackageManager().resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo != null && "android".equals(r.activityInfo.packageName)
                && Launch.start(a, homeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Our home screen. */
    static void openOwn(Activity a) {
        Intent home = homeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // As the home app we ask as the home key does; with a class name Android would make a second home screen.
        if (!isDefault(a)) home.setClass(a, HomeActivity.class);
        Launch.start(a, home);
    }

    static void openAppInfo(Activity a, String packageName) {
        Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", packageName, null));
        if (!Launch.start(a, i)) openAndroidSettings(a);
    }

    /** Opens the home app that came with the player; asks when there are several. */
    static void openFactoryHome(Activity a, Palette p) {
        List<AppEntry> all = others(a);
        if (all.isEmpty()) {
            tell(a, R.string.home_no_other_home);
        } else if (all.size() == 1) {
            open(a, all.get(0));
        } else {
            Sheet sheet = new Sheet(a, p, a.getString(R.string.home_factory_home));
            for (AppEntry e : all) sheet.action(R.drawable.home_house, e.label, () -> open(a, e));
            sheet.show();
        }
    }

    static boolean isDefault(Context c) {
        ResolveInfo r = c.getPackageManager().resolveActivity(homeIntent(), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo != null && c.getPackageName().equals(r.activityInfo.packageName);
    }

    private static void open(Activity a, AppEntry e) {
        Intent i = homeIntent().setComponent(ComponentName.unflattenFromString(e.component))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (!Launch.start(a, i)) tell(a, R.string.home_not_available);
    }

    private static List<AppEntry> others(Context c) {
        PackageManager pm = c.getPackageManager();
        List<AppEntry> out = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(homeIntent(), 0)) {
            ActivityInfo i = r.activityInfo;
            if (i == null || !usable(i.packageName, i.name, r.priority, c.getPackageName())) continue;
            out.add(new AppEntry(new ComponentName(i.packageName, i.name).flattenToString(), i.packageName,
                    r.loadLabel(pm), (i.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0));
        }
        out.sort(Comparator.comparing((AppEntry e) -> !e.system));
        return out;
    }

    /** Leaves out ourselves and Android's empty stand-in, which has a negative priority. */
    static boolean usable(String packageName, String className, int priority, String own) {
        return !own.equals(packageName) && priority >= 0 && !className.endsWith("FallbackHome");
    }

    private static Intent homeIntent() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    }

    private static void tell(Context c, int text) {
        Toast.makeText(c, text, Toast.LENGTH_LONG).show();
    }
}
