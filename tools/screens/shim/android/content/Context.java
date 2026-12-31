/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;

import java.io.File;

/** Knows the resources and forgets the settings when the tool ends. Asks no service. */
public abstract class Context {
    public static final int MODE_PRIVATE = 0;
    private static Resources resources;

    /** After the size of the screen has changed. */
    public static void fresh() {
        resources = new Resources();
    }

    public Resources.Theme getTheme() {
        return new Resources.Theme();
    }

    public Resources getResources() {
        if (resources == null) fresh();
        return resources;
    }

    public Context getApplicationContext() {
        return screens.Stage.app();
    }

    public String getPackageName() {
        return "com.hadesvault.nexusdrive";
    }

    public Object getSystemService(String name) {
        return null;
    }

    public final <T> T getSystemService(Class<T> type) {
        return null;
    }

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return screens.Prefs.of(name);
    }

    public final CharSequence getText(int id) {
        return getResources().getText(id);
    }

    public final String getString(int id) {
        return getResources().getString(id);
    }

    public final String getString(int id, Object... values) {
        return getResources().getString(id, values);
    }

    public final int getColor(int id) {
        return getResources().getColor(id);
    }

    public final Drawable getDrawable(int id) {
        return getResources().getDrawable(id);
    }

    public File getFilesDir() {
        return screens.Stage.folder("files");
    }

    public File getNoBackupFilesDir() {
        return screens.Stage.folder("nobackup");
    }

    public File getCacheDir() {
        return screens.Stage.folder("cache");
    }

    public File getExternalFilesDir(String type) {
        return screens.Stage.folder("external");
    }

    public int checkSelfPermission(String p) {
        return screens.Stage.allowed ? 0 : -1;
    }

    public android.content.pm.PackageManager getPackageManager() {
        return screens.Stage.packages();
    }

    public ClassLoader getClassLoader() {
        return Context.class.getClassLoader();
    }
}
