/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.content.SharedPreferences;

/** Keeps settings in the app's private preferences file. */
final class PrefsStore implements Settings.Store {
    private final SharedPreferences prefs;

    PrefsStore(Context context) {
        prefs = context.getSharedPreferences("nexusdrive", Context.MODE_PRIVATE);
    }

    @Override
    public String get(String name) {
        try {
            return prefs.getString(name, null);
        } catch (ClassCastException e) {
            return null;
        }
    }

    @Override
    public void put(String name, String value) {
        prefs.edit().putString(name, value).apply();
    }
}
