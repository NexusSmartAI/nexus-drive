package com.hadesvault.nexusdrive.info;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/** Opens another app in a window with a given place, if the player can do that. */
final class FreeWindow {
    /** The developer option "Enable freeform windows". Android reads it only when the player starts. */
    private static final String DEVELOPER_OPTION = "enable_freeform_support";
    /**
     * Android 9 opens a window only when the options also hold the window mode; the bounds alone are not enough.
     * There is no public setter. The entry is a plain number that an Android which does not know it ignores.
     */
    private static final String MODE_NAME = "android.activity.windowingMode";
    private static final int MODE_FREEFORM = 5;

    private FreeWindow() {
    }

    static boolean supported(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        return CameraRules.freeWindows(
                c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT),
                option(c), am != null && am.isLowRamDevice());
    }

    private static boolean option(Context c) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), DEVELOPER_OPTION, 0) != 0;
        } catch (RuntimeException e) {
            // Newer Android versions may forbid reading it.
            return false;
        }
    }

    /** Returns false when Android could not start the app. It does not say whether the window mode was obeyed. */
    static boolean open(Context context, String component, Rect bounds) {
        ComponentName name = ComponentName.unflattenFromString(component);
        if (name == null) return false;
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Bundle options = new Bundle(ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) options.putInt(MODE_NAME, MODE_FREEFORM);
        try {
            context.startActivity(intent, options);
            return true;
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Counts the starts of the player, or -1 when Android does not say. */
    static long bootCount(Context c) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
