/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetRunner;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.core.WorkCount;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The card around one widget. Its tile belongs to the picture behind the screen, see HomeStill, so it has no background. It
 * also catches faults in the views of the widget (measuring, drawing, touch), which the runner cannot see, so that they end in a message on this card only.
 */
final class WidgetCard extends FrameLayout {
    private static final List<String> LOW = Arrays.asList(WidgetSpec.WEATHER, WidgetSpec.SPEED, WidgetSpec.OBD);
    final WidgetSpec spec;
    /** Null before the widget is created and after a fault. Managed by WidgetDeck. */
    WidgetRunner runner;
    /** False until the card has its place, while it is scrolled out of sight, and while it is the hidden page. */
    boolean onScreen;
    /** Shows the fault message and waits for "Try again". */
    boolean broken;
    /** Faults in a row, the start of the present widget, and the waiting restart; see RestartRules. */
    int faults;
    long startedAt;
    Cancel restart = Cancel.NONE;

    private final BiConsumer<WidgetCard, Throwable> onFault;
    private final WorkCount work;
    /** The picture that has been counted last. */
    private long counted = -1;
    /** What the widget has drawn into the picture behind the screen, or null. */
    Still still;
    private Palette palette;
    private boolean faultSent;

    WidgetCard(Context c, Palette p, WidgetSpec spec, BiConsumer<WidgetCard, Throwable> onFault) {
        super(c);
        this.spec = spec;
        this.onFault = onFault;
        this.work = Core.get(c).work();
        this.palette = p;
        // Round corners cost the graphics chip something with each picture, and the low row draws nothing near them.
        setClipToOutline(!LOW.contains(spec.id));
        int radius = Ui.dp(c, BigPlace.holds(spec.id) ? BigPlace.CARD_RADIUS : Ui.RADIUS);
        // Its own, because a card without a background has to be round as well.
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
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

    /** Several changes before the same picture count once. */
    @Override
    public void onDescendantInvalidated(View child, View target) {
        super.onDescendantInvalidated(child, target);
        if (counted == getDrawingTime()) return;
        counted = getDrawingTime();
        work.card(spec.id);
    }

    /** Views cannot be taken away in the middle of drawing, so the answer comes a moment later. */
    private void fault(Throwable e) {
        if (faultSent) return;
        faultSent = true;
        post(() -> onFault.accept(this, e));
    }
}
