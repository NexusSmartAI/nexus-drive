/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content.res;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.util.DisplayMetrics;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/** Reads the resource folders of the sources; see screens.Res. */
public class Resources {
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String s) {
            super(s);
        }
    }

    public static class Theme {
        /** The pictures show nothing that Android draws from a style, so it is only accepted. */
        public void applyStyle(int res, boolean force) {
        }

    }

    private final Configuration config = new Configuration();

    public static Resources getSystem() {
        return new Resources();
    }

    public DisplayMetrics getDisplayMetrics() {
        return new DisplayMetrics();
    }

    public Configuration getConfiguration() {
        return config;
    }

    public CharSequence getText(int id) {
        return screens.Res.value(id);
    }

    public String getString(int id) {
        return screens.Res.value(id);
    }

    public String getString(int id, Object... values) {
        return String.format(getString(id), values);
    }

    public String getQuantityString(int id, int n, Object... values) {
        return String.format(screens.Res.plural(id, n), values);
    }

    public String getQuantityString(int id, int n) {
        return screens.Res.plural(id, n);
    }

    public String[] getStringArray(int id) {
        return screens.Res.array(id);
    }

    public CharSequence[] getTextArray(int id) {
        return getStringArray(id);
    }

    public int getColor(int id) {
        return screens.Res.color(id);
    }

    public int getColor(int id, Theme t) {
        return getColor(id);
    }

    public boolean getBoolean(int id) {
        return screens.Res.value(id).equals("true");
    }

    public int getInteger(int id) {
        return Integer.parseInt(screens.Res.value(id));
    }

    public Drawable getDrawable(int id, Theme t) {
        File f = screens.Res.file(id);
        return f == null ? null : VectorDrawable.read(f, screens.Stage.density);
    }

    public Drawable getDrawable(int id) {
        return getDrawable(id, null);
    }

    public InputStream openRawResource(int id) {
        try {
            return new FileInputStream(screens.Res.file(id));
        } catch (java.io.IOException e) {
            throw new NotFoundException(e.toString());
        }
    }

    public String getResourceEntryName(int id) {
        return screens.Res.name(id);
    }
}
