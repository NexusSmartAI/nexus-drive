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
    /** Open the floating camera window by itself, once after each start of the player. */
    static final Key<Boolean> CAMERA_AUTO = Key.bool("info.camera_auto", false);
    /** Boot count of the last automatic opening. */
    static final Key<Long> CAMERA_AUTO_BOOT = Key.number("info.camera_auto_boot", -1, -1, Integer.MAX_VALUE);
    static final Key<Boolean> WEATHER_ON = Key.bool("info.weather_on", true);

    private InfoKeys() {
    }
}
