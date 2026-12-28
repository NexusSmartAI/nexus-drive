/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.radar.client.RadarPanel;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The place where NexusRadar draws. From back to front: a sentence for the time when the helper hides the picture, the
 * picture, and a cover with the sentence of the present state. Nothing lies over a picture that Radar draws.
 */
@SuppressLint("ViewConstructor")
final class RadarView extends FrameLayout implements RadarPanel.Listener {
    private final Palette palette;
    private final IntConsumer onState;
    private final Consumer<RadarSign> onTap;
    private RadarSign shown = RadarSign.CONNECTING;
    private final RadarPanel panel;
    /** Null while the picture is free. */
    private View cover;

    /**
     * @param onState gets each new state of Radar, sometimes already during start()
     * @param onTap   does what the present sign offers
     */
    RadarView(Context c, Palette palette, IntConsumer onState, Consumer<RadarSign> onTap) {
        super(c);
        this.palette = palette;
        this.onState = onState;
        this.onTap = onTap;
        TextView behind = Ui.text(c, palette.textDim, Ui.TEXT_MIN);
        behind.setText(R.string.info_radar_no_picture);
        behind.setGravity(Gravity.CENTER);
        addView(behind, full());
        SurfaceView picture = new SurfaceView(c);
        addView(picture, full());
        panel = new RadarPanel(c, picture, this);
        setOnClickListener(v -> onTap.accept(shown));
        show(RadarSign.CONNECTING);
    }

    /** @param cover what stands over the picture until Radar answers */
    void begin(RadarSign cover) {
        show(cover);
        panel.start();
    }

    /** Radar stops drawing, the connection ends and Android takes the surface back. */
    void end() {
        panel.stop();
    }

    /** @param answer whether Radar starts; false also when its owner has not allowed it */
    void startRadar(Consumer<Boolean> answer) {
        panel.startRadar(answer);
    }

    /** For a sign that keeps the connection. */
    void show(RadarSign sign) {
        if (cover != null) removeView(cover);
        cover = null;
        shown = sign;
        boolean free = sign.link == RadarSign.Link.PICTURE;
        setContentDescription(free ? getContext().getString(R.string.info_radar_open) : null);
        if (free) return;
        Context c = getContext();
        cover = Ui.message(c, palette, c.getString(sign.text), sign.button == 0 ? null : c.getString(sign.button),
                () -> onTap.accept(sign));
        cover.setBackgroundColor(palette.surface);
        addView(cover, full());
    }

    @Override
    public void onState(int state) {
        onState.accept(state);
    }

    /** Radar draws the alert, and whether it recognises anything, into its picture. */
    @Override
    public void onAlert(int level, String text) {
    }

    private static LayoutParams full() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }
}
