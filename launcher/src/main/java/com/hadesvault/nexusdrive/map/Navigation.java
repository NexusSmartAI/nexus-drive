/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;

import java.util.Locale;

/** Opens other navigation apps. They are only started, and only after a tap. */
final class Navigation {
    static final String GOOGLE_MAPS = "com.google.android.apps.maps";
    static final String NO_PLACE = "geo:0,0";

    private Navigation() {
    }

    /** An app from the list of apps. It gets no position from us. */
    static Intent app(ComponentName name) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    /** Google Maps, looking at this place. */
    static Intent google(boolean known, double latitude, double longitude) {
        return new Intent(Intent.ACTION_VIEW, Uri.parse(place(known, latitude, longitude))).setPackage(GOOGLE_MAPS);
    }

    static String place(boolean known, double latitude, double longitude) {
        return known ? String.format(Locale.ROOT, "geo:%.5f,%.5f?z=16", latitude, longitude) : NO_PLACE;
    }
}
