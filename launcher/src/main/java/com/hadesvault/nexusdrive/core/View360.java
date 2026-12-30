/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.content.pm.PackageManager;

import com.hadesvault.radar.core.source.MakerApp;

/**
 * What we know about the 360 app of a common kind of Android 9 player: it draws its own floating window above everything,
 * always in the same size, and the user can move it. The home screen keeps a place of that size free.
 */
public final class View360 {
    public static final String PACKAGE = "com.baony.avm360";
    /** Its main screen. */
    public static final String COMPONENT = PACKAGE + "/com.baony.ui.activity.AVMBVActivity";
    /** The window with the view from above, in pixels of the screen. Views of one camera are wider and lower. */
    public static final int WINDOW_WIDTH = 364;
    public static final int WINDOW_HEIGHT = 486;

    private View360() {
    }

    /** Here the maker of the player writes which app shows the 360 view: package and class. */
    static final String APP_PROPERTY = "sys.vendor.xy360.apppkg";
    static final String CLASS_PROPERTY = "sys.vendor.xy360.appcls";

    /**
     * Whether the player has a 360 app of its maker. It holds the cameras all the time. Opening one beside it has crashed
     * the camera service of the player, also while the car drove backwards. So nothing of this app opens a camera then.
     * Radar decides by the same rule, so home and Radar can never think differently about a player.
     */
    public static boolean present(Context c) {
        return MakerApp.find(c) != null;
    }

    /** The main screen of the 360 app, as "package/class", or "" when nothing is known. */
    public static String component(Context c) {
        return component(Reversing.property(APP_PROPERTY), Reversing.property(CLASS_PROPERTY), installed(c));
    }

    static String component(String app, String screen, boolean installed) {
        if (installed) return COMPONENT;
        boolean good = app.matches("[A-Za-z0-9_.]{3,100}") && screen.matches("[A-Za-z0-9_.$]{1,150}");
        return good ? app + "/" + (screen.startsWith(".") ? app + screen : screen) : "";
    }

    public static boolean installed(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(PACKAGE, 0).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Whether the stored name of an app (package/class) is this one. */
    public static boolean is(String component) {
        return component.startsWith(PACKAGE + "/");
    }
}
