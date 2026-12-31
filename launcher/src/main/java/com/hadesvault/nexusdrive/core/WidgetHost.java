/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.content.Intent;

/**
 * What home offers to a widget. Implemented by home. Calls that do not come through the Widget interface (listeners,
 * answers of Exec, callbacks of Android) go through guard(), so that a fault becomes a failed card.
 */
public interface WidgetHost extends Guard {
    /** The home activity, for views and dialogs. Do not keep it after destroy(). */
    Context context();

    Core core();

    Palette palette();

    /**
     * What never moves in this card, drawn into the picture behind the screen together with its tile; null for only the tile.
     * Give it before the first show() and again when it has changed, not for each value. The coordinates are those of the
     * card. A theme change draws it again by itself.
     */
    default void still(Still part) {
    }

    /**
     * For a widget that opens a window of another app over its card. Android then shows the system bars in any case,
     * and all cards would move away from under the window. While any widget wants it, home does not hide the bars.
     */
    void keepBars(boolean on);

    /**
     * Whether home keeps a place free over which another app draws its own window (see View360). Then the cards must stay
     * where they are, so open other apps full screen and not in a window.
     */
    boolean keepsPlace();

    /**
     * False while home itself is hidden, for example behind another app. True while only the list of apps covers the
     * widgets. For hide(), to tell the two apart.
     */
    boolean homeVisible();

    /**
     * Whether home was left alone since that time (Core.elapsed()): no touch and no key on it, and it is not being
     * closed or built again, and the screen is on. When home then disappears, something else has covered it.
     */
    boolean untouchedSince(long elapsed);

    /** Opens the settings page of a section, by SettingsSection.id(). */
    void openSettings(String sectionId);

    /** Asks for permissions. Afterwards home calls hide() and show(), whatever the answer was. */
    void requestPermissions(String... permissions);

    /** Starts an activity. Returns false when that is not possible; never throws. */
    boolean start(Intent intent);

    /**
     * Starts a screen of another app that has to know who asks. Afterwards home calls hide() and show(), whatever the
     * answer was. Returns false when that is not possible; never throws.
     */
    boolean startAndReturn(Intent intent);
}
