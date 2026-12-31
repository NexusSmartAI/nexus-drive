/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content.res;

import java.util.Locale;

public final class Configuration {
    public static final int UI_MODE_NIGHT_MASK = 0x30;
    public static final int UI_MODE_NIGHT_NO = 0x10;
    public static final int UI_MODE_NIGHT_YES = 0x20;
    public static final int ORIENTATION_LANDSCAPE = 2;
    public static final int ORIENTATION_PORTRAIT = 1;
    public float fontScale = 1;
    public int uiMode = UI_MODE_NIGHT_YES | 1;
    public int orientation = screens.Stage.width > screens.Stage.height ? ORIENTATION_LANDSCAPE : ORIENTATION_PORTRAIT;
    public int densityDpi = Math.round(160 * screens.Stage.density);
    public int screenWidthDp = Math.round(screens.Stage.width / screens.Stage.density);
    public int screenHeightDp = Math.round(screens.Stage.height / screens.Stage.density);
    public int smallestScreenWidthDp = Math.min(screenWidthDp, screenHeightDp);

    public Configuration() {
    }

    public Configuration(Configuration o) {
        uiMode = o.uiMode;
    }

    public android.os.LocaleList getLocales() {
        return null;
    }

    public int getLayoutDirection() {
        return 0;
    }

    /** Always the same words and numbers, whatever the PC speaks. */
    static {
        Locale.setDefault(Locale.UK);
    }
}
