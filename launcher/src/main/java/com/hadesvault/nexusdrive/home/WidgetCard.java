/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetRunner;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.function.BiConsumer;

/**
 * The card around one widget. It also catches faults in the views of the widget (measuring, drawing, touch),
 * which the runner cannot see, so that they end in a message on this card only.
 */
final class WidgetCard extends FrameLayout {
    final WidgetSpec spec;
    final boolean large;
    /** Null before the widget is created and after a fault. Managed by WidgetDeck. */
    WidgetRunner runner;
    /** False while the card is scrolled out of sight. */
    boolean onScreen = true;
    /** Shows the fault message and waits for "Try again". */
    boolean broken;
    /** Faults in a row, the start of the present widget, and the waiting restart; see RestartRules. */
    int faults;
    long startedAt;
    Cancel restart = Cancel.NONE;

    private final BiConsumer<WidgetCard, Throwable> onFault;
    private Palette palette;
    private boolean faultSent;

    WidgetCard(Context c, Palette p, WidgetSpec spec, boolean large, BiConsumer<WidgetCard, Throwable> onFault) {
        super(c);
        this.spec = spec;
        this.large = large;
        this.onFault = onFault;
        this.palette = p;
        setClipToOutline(true);
        setBackground(Ui.area(c, p.surface));
        placeholder();
    }

    /** Before the widget is there: only its icon, so that the screen does not jump. */
    void placeholder() {
        removeAllViews();
        if (spec.iconRes == 0) return;
        ImageView v = new ImageView(getContext());
        v.setImageResource(spec.iconRes);
        v.setImageTintList(ColorStateList.valueOf(palette.line));
        v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        int size = Ui.dp(getContext(), 48);
        addView(v, new LayoutParams(size, size, Gravity.CENTER));
    }

    void content(View view) {
        faultSent = false;
        broken = false;
        removeAllViews();
        addView(view, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void failed(Runnable tryAgain) {
        broken = true;
        removeAllViews();
        Context c = getContext();
        CharSequence text = c.getString(R.string.home_widget_failed, c.getString(spec.titleRes));
        addView(Ui.message(c, palette, text, c.getString(R.string.home_try_again), tryAgain),
                new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void palette(Palette p) {
        palette = p;
        setBackground(Ui.area(getContext(), p.surface));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        try {
            super.onMeasure(widthSpec, heightSpec);
        } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
            fault(e);
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        try {
            super.onLayout(changed, l, t, r, b);
        } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
            fault(e);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        int saved = canvas.getSaveCount();
        try {
            super.dispatchDraw(canvas);
        } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
            canvas.restoreToCount(saved);
            fault(e);
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        try {
            return super.dispatchTouchEvent(event);
        } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
            fault(e);
            return true;
        }
    }

    /** Views cannot be taken away in the middle of drawing, so the answer comes a moment later. */
    private void fault(Throwable e) {
        if (faultSent) return;
        faultSent = true;
        post(() -> onFault.accept(this, e));
    }
}
