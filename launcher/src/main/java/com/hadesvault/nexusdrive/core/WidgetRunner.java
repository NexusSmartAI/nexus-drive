/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.view.View;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Runs one widget: keeps its calls in the right order and turns an exception into the state FAILED, so that a
 * broken widget cannot take the home screen down. Made by Registry.runner(). Main thread only.
 */
public final class WidgetRunner {
    public final WidgetSpec spec;
    private final BiConsumer<String, Throwable> report;
    private final Consumer<WidgetState> gone;
    private Widget widget;
    private boolean visible;
    private boolean failed;
    private boolean destroyed;

    WidgetRunner(WidgetSpec spec, BiConsumer<String, Throwable> report, Consumer<WidgetState> gone) {
        this.spec = spec;
        this.report = report;
        this.gone = gone;
    }

    /** Returns the view, or null when the widget has failed; home then shows its own card with "Try again". */
    public View create(WidgetHost host) {
        if (widget != null || destroyed) throw new IllegalStateException("create called twice");
        View[] view = new View[1];
        guard(() -> {
            widget = spec.factory.get();
            view[0] = widget.create(host);
            if (view[0] == null) throw new IllegalStateException("no view");
        });
        return failed ? null : view[0];
    }

    public void show() {
        if (!usable() || visible) return;
        visible = true;
        guard(widget::show);
    }

    public void hide() {
        if (!usable() || !visible) return;
        visible = false;
        guard(widget::hide);
    }

    public void trim(int level) {
        if (usable()) guard(() -> widget.trim(level));
    }

    public void theme(Palette palette) {
        if (usable()) guard(() -> widget.theme(palette));
    }

    public void destroy() {
        if (destroyed) return;
        hide();
        WidgetState last = state();
        destroyed = true;
        if (widget != null && !failed) guard(widget::destroy);
        widget = null;
        gone.accept(last);
    }

    /** For a fault in the widget's view (measuring, drawing, touch), which only home can catch. */
    public void fail(Throwable fault) {
        if (usable()) broke(fault);
    }

    /** True after an exception. The widget gets no more calls; destroy this runner and make a new one. */
    public boolean failed() {
        return failed;
    }

    public WidgetState state() {
        if (failed) return WidgetState.of(WidgetState.Status.FAILED, "");
        if (widget == null) return WidgetState.of(WidgetState.Status.NOT_CREATED, "");
        WidgetState[] s = new WidgetState[1];
        guard(() -> s[0] = widget.state());
        if (failed || s[0] == null) return WidgetState.of(WidgetState.Status.FAILED, "");
        return visible ? s[0] : WidgetState.of(WidgetState.Status.HIDDEN, s[0].code);
    }

    private boolean usable() {
        return widget != null && !failed && !destroyed;
    }

    private void guard(Runnable call) {
        try {
            call.run();
            if (!failed) return;
        } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
            if (!failed) {
                broke(e);
                return;
            }
        }
        // A listener failed inside this call, so the widget was released half way, but the call went on after that.
        Widget w = widget;
        if (w != null) quietly(w::hide);
    }

    private void broke(Throwable fault) {
        failed = true;
        report.accept("widget_" + spec.id, fault);
        release();
    }

    /** After a fault: give the widget one chance to let go of the camera, GPS and so on. */
    private void release() {
        Widget w = widget;
        if (w == null) return;
        quietly(w::hide);
        quietly(w::destroy);
        visible = false;
    }

    private static void quietly(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException | LinkageError | OutOfMemoryError ignored) {
            // Already reported as failed.
        }
    }
}
