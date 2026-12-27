package com.hadesvault.nexusos.core;

import android.content.Context;
import android.content.SharedPreferences;

/** Keeps settings in the app's private preferences file. */
final class PrefsStore implements Settings.Store {
    private final SharedPreferences prefs;

    PrefsStore(Context context) {
        prefs = context.getSharedPreferences("nexusos", Context.MODE_PRIVATE);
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
