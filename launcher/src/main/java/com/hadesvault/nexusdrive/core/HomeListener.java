/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;

/** Follows the home screen. Registered with Registry.home(). Main thread only. */
public interface HomeListener {
    /** Home is on the screen, and its first frame has been drawn. May come twice in a row. */
    void shown(Activity home);

    void hidden(Activity home);
}
