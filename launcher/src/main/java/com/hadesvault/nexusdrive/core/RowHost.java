/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.content.Intent;

/** What the settings screen offers to a section. Implemented by home. */
public interface RowHost {
    Activity activity();

    Core core();

    /** Draws the rows again. */
    void refresh();

    /** The answer comes to SettingsSection.onResult(), also after process death. Code: 0 to 255. */
    void startForResult(Intent intent, int code);

    /** The answer comes to SettingsSection.onPermissions(). Code: 0 to 255. */
    void requestPermissions(int code, String... permissions);

    /** Shows a short message. */
    void message(CharSequence text);

    /** Asks the user; runs yes only when confirmed. */
    void confirm(CharSequence title, CharSequence text, CharSequence yesLabel, Runnable yes);
}
