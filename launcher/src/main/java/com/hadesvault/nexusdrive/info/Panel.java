/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Widget;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetState;

/** What the widgets of this package share: a frame that holds either the live content or one message. */
abstract class Panel implements Widget {
    WidgetHost host;
    Palette palette;
    boolean visible;
    private FrameLayout box;
    private WidgetState state = WidgetState.of(WidgetState.Status.WAITING, "");

    // The message on the screen; textRes 0 means that the live content is shown.
    private int textRes;
    private int buttonRes;
    private Runnable tap;
    /** The content has a drawing in the picture behind the screen. */
    private boolean drawn;

    @Override
    public final View create(WidgetHost host) {
        this.host = host;
        palette = host.palette();
        box = new FrameLayout(host.context());
        created();
        return box;
    }

    /** May build what is the same before every start, for a page that slides in before it is started. */
    void created() {
    }

    @Override
    public final void show() {
        visible = true;
        start();
    }

    @Override
    public final void hide() {
        visible = false;
        stop();
    }

    abstract void start();

    /** Must also work when start() stopped half way. */
    abstract void stop();

    /** Builds the live content with the present palette. */
    abstract View content(Context c);

    @Override
    public void trim(int level) {
    }

    @Override
    public void destroy() {
        if (box != null) box.removeAllViews();
        tap = null;
    }

    @Override
    public void theme(Palette palette) {
        this.palette = palette;
        if (box == null || box.getChildCount() == 0) return;
        box.removeAllViews();
        if (textRes != 0) drawMessage();
        else place(content(host.context()));
    }

    @Override
    public final WidgetState state() {
        return state;
    }

    final void state(WidgetState.Status status, String code) {
        state = WidgetState.of(status, code);
    }

    final Core core() {
        return host.core();
    }

    final View frame() {
        return box;
    }

    /** The drawing of the live content, for the picture behind the screen. It ends by itself when a message comes. */
    final void art(Still still) {
        if (still == null && !drawn) return;
        drawn = still != null;
        host.still(still);
    }

    /** Shows a sentence instead of the content. buttonRes 0 means no action. */
    final void say(WidgetState.Status status, String code, int text, int button, Runnable onTap) {
        state(status, code);
        tap = onTap;
        if (textRes == text && buttonRes == button && box.getChildCount() > 0) return;
        textRes = text;
        buttonRes = button;
        drawMessage();
    }

    /** Makes sure that the live content is on the screen. Returns true when it was built just now. */
    final boolean live(WidgetState.Status status, String code) {
        state(status, code);
        if (textRes == 0 && box.getChildCount() > 0) return false;
        textRes = 0;
        buttonRes = 0;
        tap = null;
        box.removeAllViews();
        place(content(host.context()));
        return true;
    }

    /** Forgets what is on the screen, so that the next call builds it again. */
    final void reset() {
        art(null);
        box.removeAllViews();
        textRes = 0;
        buttonRes = 0;
        tap = null;
    }

    private void place(View v) {
        box.addView(v, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void drawMessage() {
        Context c = host.context();
        art(null);
        box.removeAllViews();
        place(message(c, c.getString(textRes), buttonRes == 0 ? null : c.getString(buttonRes), this::tapped));
    }

    /** The look of a message. @param button null for none */
    View message(Context c, String sentence, String button, Runnable onTap) {
        return Ui.message(c, palette, sentence, button, onTap);
    }

    private void tapped() {
        if (tap != null) tap.run();
    }
}
