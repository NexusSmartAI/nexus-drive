/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.view.Surface;

import com.hadesvault.nexusdrive.core.Reversing;
import com.hadesvault.radar.core.source.CameraGuard;

import java.util.Collections;
import java.util.List;

/**
 * One use of one camera, from opening to closing. It is never opened a second time: a new try needs a new object,
 * and only the user or a newly shown screen makes one.
 *
 * It never takes the camera from another app: it opens only after Android has said that the camera is free. As soon
 * as another app takes it, or on any error, it lets go. It also never opens a camera while the car drives backwards, and
 * lets go when that begins, as far as the player tells it (see Reversing). All camera calls run on an own thread that ends with it.
 */
final class CameraPreview {
    /** Results, on the main thread, and none after close(). */
    interface Listener {
        /** The first picture is about to come. */
        void onRunning(int bufferWidth, int bufferHeight, int sensorDegrees);

        /** Finished. Codes: busy, taken, error, no_camera, refused, reversing. */
        void onStopped(String code);
    }

    /** Includes the time that our own last preview may still need to close. */
    private static final long FREE_WAIT_MS = 1500;
    private static final long QUIT_WAIT_MS = 5000;
    /** So often it looks whether the car drives backwards. */
    private static final long LOOK_MS = 300;

    private final CameraManager manager;
    private final String id;
    private final SurfaceTexture texture;
    private final int viewW;
    private final int viewH;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final HandlerThread thread = new HandlerThread("nexusdrive-camera");
    private final Handler handler;

    private final Context app;

    // Main thread only.
    private boolean told;

    // Camera thread only.
    private boolean ending;
    private boolean opening;
    private boolean watching;
    private boolean releaseTexture;
    private CameraDevice device;
    private Surface surface;
    private int bufferW;
    private int bufferH;
    private int sensor;

    CameraPreview(Context app, String id, SurfaceTexture texture, int viewW, int viewH, Listener listener) {
        this.app = app;
        manager = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
        this.id = id;
        this.texture = texture;
        this.viewW = viewW;
        this.viewH = viewH;
        this.listener = listener;
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    void open() {
        handler.post(this::waitUntilFree);
    }

    /**
     * Lets the camera go. Returns at once; the closing runs on the camera thread.
     *
     * @param alsoTexture true when the view has given up its texture, which is then released after the camera
     */
    void close(boolean alsoTexture) {
        told = true;
        boolean alive = handler.post(() -> {
            if (alsoTexture) {
                releaseTexture = true;
                if (ending && device == null && !opening) texture.release();
            }
            end(null);
        });
        if (!alive && alsoTexture) texture.release();
    }

    boolean uses(SurfaceTexture other) {
        return texture == other;
    }

    private final CameraManager.AvailabilityCallback free = new CameraManager.AvailabilityCallback() {
        @Override
        public void onCameraAvailable(String cameraId) {
            if (cameraId.equals(id) && watching) openNow();
        }
    };

    private final Runnable notFree = () -> {
        if (watching) end("busy");
    };

    private static boolean reversing() {
        return Reversing.now() == Reversing.State.YES;
    }

    /** From the first moment to the end. */
    private void lookBack() {
        if (ending) return;
        if (reversing()) end("reversing");
        else handler.postDelayed(this::lookBack, LOOK_MS);
    }

    private void waitUntilFree() {
        lookBack();
        if (ending) return;
        if (manager == null) {
            end("no_camera");
            return;
        }
        try {
            CameraCharacteristics k = manager.getCameraCharacteristics(id);
            List<int[]> sizes = CameraList.sizes(k);
            int i = CameraRules.previewSize(sizes, viewW, viewH);
            if (i < 0) {
                end("no_camera");
                return;
            }
            bufferW = sizes.get(i)[0];
            bufferH = sizes.get(i)[1];
            Integer degrees = k.get(CameraCharacteristics.SENSOR_ORIENTATION);
            sensor = degrees == null ? 0 : degrees;
            watching = true;
            // Android calls back at once with the present state of every camera.
            manager.registerAvailabilityCallback(free, handler);
            handler.postDelayed(notFree, FREE_WAIT_MS);
        } catch (CameraAccessException | RuntimeException e) {
            end("no_camera");
        }
    }

    private void stopWatching() {
        if (!watching) return;
        watching = false;
        handler.removeCallbacks(notFree);
        manager.unregisterAvailabilityCallback(free);
    }

    /** The permission is checked by the widget; without it Android throws and that is handled. */
    @SuppressLint("MissingPermission")
    private void openNow() {
        stopWatching();
        if (ending) return;
        if (reversing()) {
            end("reversing");
            return;
        }
        // The card does not come here then. This is the last lock, because the camera service has crashed from it.
        // Radar's rule is asked at each opening: a maker's 360 app, a crash, or an owner who has not been asked yet.
        if (CameraGuard.forbidden(app)) {
            end("refused");
            return;
        }
        opening = true;
        try {
            manager.openCamera(id, new DeviceState(), handler);
        } catch (CameraAccessException | RuntimeException e) {
            opening = false;
            end(e instanceof SecurityException ? "refused" : "error");
        }
    }

    private final class DeviceState extends CameraDevice.StateCallback {
        @Override
        public void onOpened(CameraDevice d) {
            opening = false;
            device = d;
            if (ending) shut();
            else startPreview();
        }

        @Override
        public void onDisconnected(CameraDevice d) {
            opening = false;
            device = d;
            finish("taken");
        }

        @Override
        public void onError(CameraDevice d, int error) {
            opening = false;
            device = d;
            finish(error == ERROR_CAMERA_IN_USE || error == ERROR_MAX_CAMERAS_IN_USE ? "busy" : "error");
        }

        @Override
        public void onClosed(CameraDevice d) {
            quit();
        }

        private void finish(String code) {
            if (ending) shut();
            else end(code);
        }
    }

    @SuppressWarnings("deprecation") // The replacement needs API 28.
    private void startPreview() {
        try {
            texture.setDefaultBufferSize(bufferW, bufferH);
            surface = new Surface(texture);
            CaptureRequest.Builder request = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(surface);
            device.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(CameraCaptureSession session) {
                    if (ending) return;
                    try {
                        session.setRepeatingRequest(request.build(), null, handler);
                    } catch (CameraAccessException | RuntimeException e) {
                        end("error");
                        return;
                    }
                    main.post(() -> {
                        if (!told) listener.onRunning(bufferW, bufferH, sensor);
                    });
                }

                @Override
                public void onConfigureFailed(CameraCaptureSession session) {
                    end("error");
                }
            }, handler);
        } catch (CameraAccessException | RuntimeException e) {
            end("error");
        }
    }

    /** The one way out. A code is told to the listener; null means that close() was called. */
    private void end(String code) {
        if (ending) return;
        ending = true;
        stopWatching();
        if (code != null) {
            main.post(() -> {
                if (told) return;
                told = true;
                listener.onStopped(code);
            });
        }
        // While Android is still opening the camera, the thread must stay to receive and close it.
        if (!opening) shut();
    }

    private void shut() {
        if (device != null) {
            try {
                device.close();
            } catch (RuntimeException e) {
                // The camera service has died; it holds nothing for us any more.
            }
            handler.postDelayed(this::quit, QUIT_WAIT_MS);
        } else {
            quit();
        }
        device = null;
        if (surface != null) surface.release();
        surface = null;
        if (releaseTexture) texture.release();
    }

    private void quit() {
        thread.quitSafely();
    }
}
