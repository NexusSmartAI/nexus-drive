/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.view.KeyEvent;

/** Follows the home screen. Registered with Registry.home(). Main thread only. */
public interface HomeListener {
    /** Home is on the screen, and its first frame has been drawn. May come twice in a row. */
    void shown(Activity home);

    void hidden(Activity home);

    /**
     * A key has reached home, for example from the steering wheel. Only to know about it: what the key does is not changed,
     * and a media key still goes on to the app that plays.
     */
    default void key(KeyEvent event) {
    }
}
