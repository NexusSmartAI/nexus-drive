/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.view.Display;
import android.view.Gravity;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.function.Consumer;

/**
 * Shows one camera directly. The picture is covered until a new frame has come, and the preview ends when the frames
 * stop, so that an old picture is never taken for a live one.
 */
final class DirectView extends FrameLayout implements TextureView.SurfaceTextureListener {
    private static final long FIRST_FRAME_MS = 5000;
    private static final long FRAME_MS = 1500;

    private final Exec exec;
    private final String cameraId;
    private final Runnable onLive;
    private final Consumer<String> onStopped;
    private final TextureView picture;
    private final TextView cover;
    private final Matrix matrix = new Matrix();
    /** The newest preview, also after its end, because it may still have to release the texture. */
    private CameraPreview preview;
    private Cancel watch = Cancel.NONE;
    private boolean wanted;
    private boolean running;
    private long frameAt;
    private int bufferW;
    private int bufferH;
    private int sensor;

    /** @param onStopped gets a fixed code; the preview has already let the camera go */
    DirectView(Context c, Palette p, Exec exec, String cameraId, Runnable onLive, Consumer<String> onStopped) {
        super(c);
        this.exec = exec;
        this.cameraId = cameraId;
        this.onLive = onLive;
        this.onStopped = onStopped;
        picture = new TextureView(c);
        picture.setSurfaceTextureListener(this);
        addView(picture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        cover = Ui.text(c, p.textDim, Ui.TEXT_MIN);
        cover.setText(R.string.info_camera_starting);
        cover.setGravity(Gravity.CENTER);
        cover.setBackgroundColor(p.surface);
        addView(cover, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void begin() {
        if (wanted) return;
        wanted = true;
        if (picture.isAvailable()) open(picture.getSurfaceTexture());
    }

    /** Lets the camera go at once. */
    void end() {
        wanted = false;
        running = false;
        watch.cancel();
        cover.setVisibility(VISIBLE);
        if (preview != null) preview.close(false);
        OwnCamera.use(null);
    }

    private void open(SurfaceTexture texture) {
        running = false;
        OwnCamera.use(cameraId);
        preview = new CameraPreview(getContext().getApplicationContext(), cameraId, texture,
                Math.max(1, picture.getWidth()), Math.max(1, picture.getHeight()), new CameraPreview.Listener() {
            @Override
            public void onRunning(int w, int h, int degrees) {
                bufferW = w;
                bufferH = h;
                sensor = degrees;
                running = true;
                turn();
                frameAt = Core.elapsed();
                watch.cancel();
                watch = exec.later(FIRST_FRAME_MS, () -> check(FIRST_FRAME_MS));
            }

            @Override
            public void onStopped(String code) {
                stopped(code);
            }
        });
        preview.open();
    }

    private void check(long limit) {
        if (!running) return;
        long age = Core.elapsed() - frameAt;
        if (age >= limit) stopped("frozen");
        else watch = exec.later(limit - age + 1, () -> check(FRAME_MS));
    }

    private void stopped(String code) {
        if (!wanted) return;
        end();
        onStopped.accept(code);
    }

    private void turn() {
        if (bufferW == 0) return;
        Display d = getDisplay();
        int degrees = d == null ? 0 : d.getRotation() * 90;
        int w = picture.getWidth();
        int h = picture.getHeight();
        float[] f = CameraRules.fit(bufferW, bufferH, sensor, degrees, w, h);
        matrix.setScale(f[0], f[1], w / 2f, h / 2f);
        matrix.postRotate(f[2], w / 2f, h / 2f);
        picture.setTransform(matrix);
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture texture, int w, int h) {
        if (wanted) open(texture);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int w, int h) {
        turn();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
        running = false;
        watch.cancel();
        cover.setVisibility(VISIBLE);
        if (preview == null || !preview.uses(texture)) return true;
        // The camera may still write into it: the preview releases it after the camera.
        preview.close(true);
        preview = null;
        OwnCamera.use(null);
        return false;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture texture) {
        if (!running) return;
        frameAt = Core.elapsed();
        if (cover.getVisibility() == View.GONE) return;
        cover.setVisibility(GONE);
        watch.cancel();
        watch = exec.later(FRAME_MS, () -> check(FRAME_MS));
        onLive.run();
    }
}
