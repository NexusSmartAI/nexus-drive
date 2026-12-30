/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * The big place of the home screen: one card after the other as pages, with their names above. A swipe to the side or a tap
 * on a name turns the page. With one card there are no names.
 * Radar draws on a surface that lies below our window and is seen through a hole in it. Such a hole does not slide well: Android
 * moves it later than the rest, and the map would be missing there. So before a page moves, both widgets are hidden, which
 * gives the surface back; the new one is shown when its page has arrived.
 */
@SuppressLint("ViewConstructor")
final class BigPlace extends ViewGroup {
    private static final long SLIDE_MS = 180;
    /** Between the names and the card, in dp. It belongs to the names as a place for the finger. */
    private static final int BELOW_NAMES = 8;

    private final LinearLayout names;
    private final Runnable seenChanged;
    private final Consumer<String> turned;
    private final int least;
    private Palette palette;
    private List<WidgetCard> cards = Collections.emptyList();
    private int current;
    private boolean sliding;
    private float downX;
    private float downY;
    /** The present touch cannot become a swipe any more: it was one already, or there are two fingers. */
    private boolean decided = true;

    /**
     * @param seenChanged after this rests() has other answers
     * @param turned      gets the widget ID of a page that the user has chosen
     */
    BigPlace(Context c, Palette p, Runnable seenChanged, Consumer<String> turned) {
        super(c);
        palette = p;
        this.seenChanged = seenChanged;
        this.turned = turned;
        least = Ui.dp(c, Swipe.LEAST_DP);
        names = new LinearLayout(c);
        addView(names);
    }

    /** Takes over the pages. The present one stays when it is still there. */
    void cards(List<WidgetCard> now) {
        if (now.equals(cards)) return;
        String before = cards.isEmpty() ? "" : cards.get(current).spec.id;
        endSlide();
        for (WidgetCard c : cards) {
            if (!now.contains(c)) removeView(c);
        }
        cards = now;
        for (WidgetCard c : cards) {
            if (c.getParent() == null) addView(c);
        }
        current = find(before);
        drawNames();
        arrange();
    }

    /** Without a slide. The caller knows the page already, so turned is not called. */
    void page(String id) {
        int wanted = find(id);
        if (wanted == current && !sliding) return;
        endSlide();
        current = wanted;
        arrange();
        seenChanged.run();
    }

    void palette(Palette p) {
        palette = p;
        drawNames();
    }

    /** Whether this is the page that is seen, and it does not move. */
    boolean rests(WidgetCard c) {
        return !sliding && current < cards.size() && cards.get(current) == c;
    }

    private int find(String id) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).spec.id.equals(id)) return i;
        }
        return 0;
    }

    private void arrange() {
        for (int i = 0; i < cards.size(); i++) cards.get(i).setVisibility(i == current ? VISIBLE : INVISIBLE);
        markName();
        // Android looks for the hole of a surface only during a layout.
        requestLayout();
    }

    /** @param side 1 when the new page comes from the right, -1 from the left */
    private void turn(int to, int side) {
        if (to >= cards.size()) return;
        endSlide();
        if (to == current) {
            seenChanged.run();
            return;
        }
        current = to;
        sliding = true;
        turned.accept(cards.get(to).spec.id);
        seenChanged.run();
        arrange();
        WidgetCard next = cards.get(to);
        next.setTranslationX(side * getWidth());
        next.animate().translationX(0).setDuration(SLIDE_MS).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    sliding = false;
                    seenChanged.run();
                });
    }

    private void endSlide() {
        for (WidgetCard c : cards) {
            // Without its end action.
            c.animate().cancel();
            c.setTranslationX(0);
        }
        sliding = false;
    }

    private void drawNames() {
        names.removeAllViews();
        names.setVisibility(cards.size() > 1 ? VISIBLE : GONE);
        if (cards.size() < 2) return;
        Context c = getContext();
        for (int i = 0; i < cards.size(); i++) {
            int page = i;
            TextView t = Ui.text(c, palette.text, 20);
            t.setText(cards.get(i).spec.titleRes);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setFocusable(true);
            t.setOnClickListener(v -> {
                if (page != current) turn(page, page > current ? 1 : -1);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.leftMargin = Ui.dp(c, BELOW_NAMES);
            names.addView(t, lp);
        }
        markName();
    }

    /** Changes the names in place, so that a screen reader stays where it is. "Selected" is spoken by Android. */
    private void markName() {
        for (int i = 0; i < names.getChildCount(); i++) {
            TextView t = (TextView) names.getChildAt(i);
            boolean on = i == current;
            t.setTextColor(on ? palette.text : palette.textDim);
            t.setTypeface(Typeface.create(on ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
            t.setBackground(new InsetDrawable(area(on), 0, 0, 0, Ui.dp(getContext(), BELOW_NAMES)));
            t.setSelected(on);
        }
    }

    /** The present page is told by its colour and by a line, not by colour alone. */
    private Drawable area(boolean on) {
        Context c = getContext();
        Drawable area = Ui.touchArea(c, on ? palette.raised : palette.surface, palette.text);
        if (!on) return area;
        GradientDrawable line = new GradientDrawable();
        line.setColor(palette.accent);
        line.setCornerRadius(Ui.dp(c, 2));
        LayerDrawable both = new LayerDrawable(new Drawable[]{area, line});
        both.setLayerGravity(1, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        both.setLayerSize(1, Ui.dp(c, 56), Ui.dp(c, 4));
        both.setLayerInsetBottom(1, Ui.dp(c, 4));
        return both;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        return follow(e);
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The names do the same with a click.
    public boolean onTouchEvent(MotionEvent e) {
        follow(e);
        return cards.size() > 1;
    }

    /** @return true when this touch has just become a swipe, so that the card gets no tap */
    private boolean follow(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                decided = cards.size() < 2;
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                decided = true;
                return false;
            case MotionEvent.ACTION_MOVE:
                int direction = decided ? 0 : Swipe.direction(e.getX() - downX, e.getY() - downY, least);
                if (direction == 0) return false;
                decided = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                // There are two pages, so a swipe to either side leads to the other one. Not in the middle of a touch event.
                post(() -> {
                    if (cards.size() > 1) turn((current + 1) % cards.size(), -direction);
                });
                return true;
            default:
                return false;
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        int above = above();
        int wide = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY);
        names.measure(wide, MeasureSpec.makeMeasureSpec(above, MeasureSpec.EXACTLY));
        for (WidgetCard c : cards) c.measure(wide, MeasureSpec.makeMeasureSpec(Math.max(0, h - above), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int above = above();
        names.layout(0, 0, r - l, above);
        for (WidgetCard c : cards) c.layout(0, above, r - l, b - t);
    }

    private int above() {
        return cards.size() > 1 ? Ui.dp(getContext(), HomePlan.NAMES_HEIGHT) : 0;
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }
}
