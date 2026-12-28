/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;

/** Opens another app in a window over a card, if the player can do that. */
public final class FreeWindow {
    /** The developer option "Enable freeform windows". Android reads it only when the player starts. */
    private static final String DEVELOPER_OPTION = "enable_freeform_support";
    /**
     * Android 9 opens a window only when the options also hold the window mode; the bounds alone are not enough.
     * There is no public setter. The entry is a plain number that an Android which does not know it ignores.
     */
    private static final String MODE_NAME = "android.activity.windowingMode";
    private static final int MODE_FREEFORM = 5;
    /** Android does not make windows smaller than this. */
    private static final int LEAST_DP = 220;

    private FreeWindow() {
    }

    public static boolean supported(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        return possible(c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT),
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

    /**
     * Whether Android opens windows with bounds. This is what Android 9 looks at when it starts: the device feature
     * or the developer option. The option alone does not help on a player that calls itself a low memory device.
     */
    static boolean possible(boolean feature, boolean developerOption, boolean lowMemoryDevice) {
        return feature || developerOption && !lowMemoryDevice;
    }

    /** Returns false when Android could not start the app. It does not say whether the window mode was obeyed. */
    public static boolean open(Context context, Intent intent, Rect bounds) {
        Bundle options = new Bundle(ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) options.putInt(MODE_NAME, MODE_FREEFORM);
        try {
            context.startActivity(new Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options);
            return true;
        } catch (ActivityNotFoundException | SecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    /** The place of a view on the screen as bounds for a window, or null when that makes no sense now. */
    public static Rect over(View v) {
        WindowManager wm = (WindowManager) v.getContext().getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return null;
        DisplayMetrics screen = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(screen);
        int[] at = new int[2];
        v.getLocationOnScreen(at);
        int[] w = place(at[0], at[1], v.getWidth(), v.getHeight(), screen.widthPixels, screen.heightPixels,
                Ui.dp(v.getContext(), LEAST_DP));
        return w == null ? null : new Rect(w[0], w[1], w[2], w[3]);
    }

    /**
     * The window over a card, at least min wide and high and completely on the screen.
     *
     * @return left, top, right, bottom; null when the sizes make no sense
     */
    static int[] place(int left, int top, int width, int height, int screenW, int screenH, int min) {
        if (width <= 0 || height <= 0 || screenW <= 0 || screenH <= 0) return null;
        int w = Math.min(screenW, Math.max(width, min));
        int h = Math.min(screenH, Math.max(height, min));
        int x = Math.max(0, Math.min(screenW - w, left - (w - width) / 2));
        int y = Math.max(0, Math.min(screenH - h, top - (h - height) / 2));
        return new int[]{x, y, x + w, y + h};
    }

    /** Counts the starts of the player, or -1 when Android does not say. */
    public static long bootCount(Context c) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
