/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.view.View;

/**
 * A live part of the home screen. Home never calls these methods directly but through WidgetRunner, which keeps
 * the order create, (show, hide)*, destroy and catches faults. All calls are on the main thread.
 */
public interface Widget {
    /**
     * Builds the view. No disk, network, sensors or listeners yet. The view fills the card that home draws and
     * must work at any size from 200x120 dp. It has no background of its own unless it paints everything.
     */
    View create(WidgetHost host);

    /** The widget can be seen now: start listening and refresh. Check permissions here, not in create(). */
    void show();

    /** The widget cannot be seen: stop all work, listeners, timers and threads. */
    void hide();

    /** Free caches. The level is that of ComponentCallbacks2.onTrimMemory. May come in any state. */
    void trim(int level);

    /** Release everything. hide() has been called before if needed. */
    void destroy();

    /** The colours have changed. */
    void theme(Palette palette);

    /** For the diagnostics file. Must be cheap. */
    WidgetState state();
}
