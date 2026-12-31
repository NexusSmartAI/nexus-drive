/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Key;

/** The settings of this package. */
final class InfoKeys {
    /** How the camera card works, from the least to the most intrusive. */
    enum CameraMode { SHORTCUT, WINDOW, DIRECT }

    /** Flattened component name of the camera app, or "". */
    static final Key<String> CAMERA_APP = Key.text("info.camera_app", "", 300);
    static final Key<CameraMode> CAMERA_MODE = Key.choice("info.camera_mode", CameraMode.SHORTCUT);
    /** Camera2 ID for the direct preview, or "" for none. */
    static final Key<String> CAMERA_ID = Key.text("info.camera_id", "", 60);
    /** What the player has done with the window so far. */
    enum WindowTrial {
        UNKNOWN, WORKS,
        /** The last time home disappeared soon after. The app may have covered it, or something else did. */
        DOUBT,
        /** That happened twice in a row: the app covers home instead of staying over the card. */
        FULL_SCREEN
    }

    /** Open the floating camera window by itself when home opens. Counts only in the mode WINDOW. */
    static final Key<Boolean> CAMERA_AUTO = Key.bool("info.camera_auto", true);
    static final Key<WindowTrial> CAMERA_WINDOW = Key.choice("info.camera_window", WindowTrial.UNKNOWN);
    /** Time of the last automatic opening, in milliseconds since the start of the player. */
    static final Key<Long> CAMERA_AUTO_AT = Key.number("info.camera_auto_at", -1, -1, Long.MAX_VALUE);
    /** Boot count of the last automatic opening. */
    static final Key<Long> CAMERA_AUTO_BOOT = Key.number("info.camera_auto_boot", -1, -1, Integer.MAX_VALUE);
    /** The sign on the camera card that the window of the 360 app can be moved there. */
    static final Key<Boolean> CAMERA_PLACE_HINT = Key.bool("info.camera_place_hint", true);
    /** On so many starts of home that sign has been shown. */
    static final Key<Long> CAMERA_PLACE_SEEN = Key.number("info.camera_place_seen", 0, 0, 1000);
    /** The 360 app of the player has once been chosen by itself. After that only the user decides. */
    static final Key<Boolean> CAMERA_APP_FOUND = Key.bool("info.camera_app_found", false);
    /** Flattened component name of the app for the phone, or "" for the known one that is installed. */
    static final Key<String> PHONE_APP = Key.text("info.phone_app", "", 300);
    static final Key<Boolean> WEATHER_ON = Key.bool("info.weather_on", true);

    private InfoKeys() {
    }
}
