/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.core.Cancel;

import java.util.function.Consumer;

/**
 * The camera that the camera card shows itself. The Radar card passes it on to Radar, which would take the home screen for
 * another app otherwise and close its own cameras. Main thread only; free of Android types.
 */
final class OwnCamera {
    private static String id;
    private static Consumer<String> listener = x -> { };

    private OwnCamera() {
    }

    /** Before the camera is opened, or with null when it is let go. */
    static void use(String cameraId) {
        if (cameraId == null ? id == null : cameraId.equals(id)) return;
        id = cameraId;
        listener.accept(id);
    }

    /** One listener; a new one replaces the old one. It hears the present camera at once, or null. */
    static Cancel listen(Consumer<String> l) {
        listener = l;
        l.accept(id);
        return () -> {
            if (listener == l) listener = x -> { };
        };
    }
}
