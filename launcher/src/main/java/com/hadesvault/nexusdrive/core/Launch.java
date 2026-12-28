/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;

import com.hadesvault.nexusdrive.home.SettingsActivity;

/** Starts other screens and apps without ever throwing. */
public final class Launch {
    private Launch() {
    }

    /** @return false when Android could not start it */
    public static boolean start(Context context, Intent intent) {
        return start(context, intent, null);
    }

    /**
     * Opens an app chosen with Row.app().
     *
     * @param component flattened component name; empty or damaged gives false
     * @param bounds    wanted window on the screen, or null. Works only where the player supports free windows;
     *                  elsewhere Android ignores it and opens the app full screen
     */
    public static boolean app(Context context, String component, Rect bounds) {
        ComponentName name = component == null ? null : ComponentName.unflattenFromString(component);
        if (name == null) return false;
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        ActivityOptions options = null;
        if (bounds != null) {
            options = ActivityOptions.makeBasic();
            options.setLaunchBounds(bounds);
        }
        return start(context, intent, options);
    }

    /** Opens our own settings, for activities outside home. Widgets use WidgetHost.openSettings(). */
    public static boolean settings(Context context, String sectionId) {
        return start(context, SettingsActivity.intent(context, sectionId));
    }

    /** Opens Android's page for this app, where a refused permission can still be given. */
    public static boolean ownAppInfo(Context context) {
        return start(context, new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.getPackageName(), null)));
    }

    /** As start(), but the other app learns who asks, and the activity gets onActivityResult(). */
    public static boolean forResult(Activity activity, Intent intent, int code) {
        try {
            activity.startActivityForResult(intent, code);
            return true;
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean start(Context context, Intent intent, ActivityOptions options) {
        if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent, options == null ? null : options.toBundle());
            return true;
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }
}
