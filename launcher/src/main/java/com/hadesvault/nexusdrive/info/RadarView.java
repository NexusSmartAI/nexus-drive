/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.radar.client.RadarContract;
import com.hadesvault.radar.client.RadarPanel;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The place where the built-in Radar draws, from its own process. From back to front: a sentence for the time when the
 * helper hides the picture, the picture, and a cover with the sentence of the present state. Nothing lies over a picture that Radar draws.
 */
@SuppressLint("ViewConstructor")
final class RadarView extends FrameLayout implements RadarPanel.Listener {
    private final IntConsumer onState;
    private final Consumer<RadarSign> onTap;
    private RadarSign shown = RadarSign.CONNECTING;
    private int state = RadarPanel.STATE_CONNECTING;
    /** A SET_UP_ value of RadarContract. */
    private int setUp = RadarContract.SET_UP_DONE;
    private final RadarPanel panel;
    private final Palette palette;
    /** Seen only while the helper hides the picture. */
    private final View behind;
    private Cancel ownCamera = Cancel.NONE;
    /** Null while the picture is free. */
    private View cover;

    /**
     * @param onState gets each new state of Radar, sometimes already during start()
     * @param onTap   does what the present sign offers
     */
    RadarView(Context c, Palette palette, IntConsumer onState, Consumer<RadarSign> onTap) {
        super(c);
        this.onState = onState;
        this.onTap = onTap;
        this.palette = palette;
        behind = new RadarCover(c, palette, false, c.getString(R.string.info_radar_no_picture), null, null);
        addView(behind, full());
        SurfaceView picture = new SurfaceView(c);
        addView(picture, full());
        // The panel service of this app, not the one of the separate app NexusRadar.
        panel = new RadarPanel(c, picture, this, c.getPackageName());
        // All themes are dark. This view is made again when the theme changes, so the panel hears its name each time.
        panel.night(true);
        panel.theme(palette.theme.name());
        setOnClickListener(v -> onTap.accept(shown));
        show(RadarSign.CONNECTING);
    }

    /** @param cover what stands over the picture until Radar answers */
    void begin(RadarSign cover) {
        show(cover);
        ownCamera.cancel();
        ownCamera = OwnCamera.listen(panel::ownCamera);
        panel.start();
    }

    /** Radar stops drawing, the connection ends and Android takes the surface back. */
    void end() {
        ownCamera.cancel();
        ownCamera = Cancel.NONE;
        panel.stop();
        // The picture is gone. When the page of Radar slides in again, a sentence stands there and not an empty place.
        if (shown.link == RadarSign.Link.PICTURE) show(RadarSign.CONNECTING);
    }

    /** Without a tap: Radar decides whether its owner wants that, and allows it once in each start of the player. */
    void startWithCar() {
        panel.startRadar(started -> { });
    }

    /** After a tap. @param answer false when only the pages of Radar can go on */
    void startNow(Consumer<Boolean> answer) {
        panel.startNow(answer);
    }

    RadarSign shown() {
        return shown;
    }

    /** A SET_UP_ value of RadarContract. */
    int setUp() {
        return setUp;
    }

    /** For a sign that keeps the connection. */
    void show(RadarSign sign) {
        if (cover != null) removeView(cover);
        cover = null;
        shown = sign;
        boolean free = sign.link == RadarSign.Link.PICTURE;
        // Never two sentences, and no work for the one that is covered.
        behind.setVisibility(free ? VISIBLE : INVISIBLE);
        setContentDescription(free ? getContext().getString(R.string.info_radar_open) : null);
        if (free) return;
        Context c = getContext();
        cover = new RadarCover(c, palette, true, c.getString(sign.text), sign.button == 0 ? null : c.getString(sign.button),
                () -> onTap.accept(sign));
        addView(cover, full());
    }

    @Override
    public void onState(int state) {
        this.state = state;
        onState.accept(state);
    }

    /** Comes before the state; later only when it has changed. */
    @Override
    public void onSetUp(int setUp) {
        if (setUp == this.setUp) return;
        this.setUp = setUp;
        if (state == RadarContract.STATE_STOPPED) onState.accept(state);
    }

    /** Radar draws the alert, and whether it recognises anything, into its picture. */
    @Override
    public void onAlert(int level, String text) {
    }

    private static LayoutParams full() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }
}
