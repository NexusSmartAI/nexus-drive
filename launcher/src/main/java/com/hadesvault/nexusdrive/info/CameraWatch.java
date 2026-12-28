/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;

import com.hadesvault.nexusdrive.core.Core;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/** Knows whether any camera that Android offers to apps is in use. It opens none itself. Main thread only. */
final class CameraWatch extends CameraManager.AvailabilityCallback {
    /** In this time Android tells the present state of every camera; that is no news. */
    private static final long PRESENT_MS = 2000;

    private final CameraManager manager;
    private final Consumer<String> appeared;
    private final long began = Core.elapsed();
    private final Set<String> busy = new HashSet<>();

    /**
     * Android tells the present state of every camera a moment later.
     *
     * @param appeared gets the ID of a camera that becomes available after that; may be null
     */
    CameraWatch(Context app, Consumer<String> appeared) {
        this.appeared = appeared;
        manager = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
        if (manager == null) return;
        try {
            manager.registerAvailabilityCallback(this, new Handler(Looper.getMainLooper()));
        } catch (RuntimeException e) {
            // Without the camera service there is nothing to protect.
        }
    }

    boolean inUse() {
        return !busy.isEmpty();
    }

    void end() {
        if (manager == null) return;
        try {
            manager.unregisterAvailabilityCallback(this);
        } catch (RuntimeException e) {
            // It was never registered.
        }
    }

    @Override
    public void onCameraAvailable(String id) {
        busy.remove(id);
        if (appeared != null && Core.elapsed() - began >= PRESENT_MS) appeared.accept(id);
    }

    @Override
    public void onCameraUnavailable(String id) {
        busy.add(id);
    }
}
