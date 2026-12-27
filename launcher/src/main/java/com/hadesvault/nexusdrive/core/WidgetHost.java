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

    /** True when the widget has the large place. Home destroys and creates the widget again when this changes. */
    boolean large();

    /**
     * For a widget that opens a window of another app over its card. Android then shows the system bars in any case,
     * and all cards would move away from under the window. While this is on, home never hides the bars.
     */
    void keepBars(boolean on);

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
