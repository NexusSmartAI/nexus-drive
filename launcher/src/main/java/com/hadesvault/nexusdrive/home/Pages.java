/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import com.hadesvault.nexusdrive.core.Ui;

import java.util.Collections;
import java.util.List;

/**
 * Cards as pages in one field, of which one is seen. A swipe to the side with one finger turns the page; the place around it
 * hands its touches to follow(). While a page moves no card counts as seen, so the widgets rest and the slide only moves
 * pictures that are there already.
 */
@SuppressLint("ViewConstructor")
final class Pages extends ViewGroup {
    interface Listener {
        /** rests() has other answers now. */
        void seenChanged();

        /** Another page is the present one, for whatever reason. */
        void pageChanged();

        /** The user has chosen a page, by its widget ID. */
        void turned(String id);
    }

    private static final long SLIDE_MS = 180;

    private final Listener listener;
    /** The old page leaves as a picture. Not for a page that is a surface: Android moves the hole for it later than the rest. */
    private final boolean together;
    private final int least;
    private List<WidgetCard> cards = Collections.emptyList();
    /** What moves for each card: itself, or a view around it. */
    private List<? extends View> pages = Collections.emptyList();
    private int current;
    private boolean sliding;
    private float downX;
    private float downY;
    /** The present touch cannot become a swipe any more: it was one already, or there are two fingers. */
    private boolean decided = true;

    Pages(Context c, boolean together, Listener listener) {
        super(c);
        this.together = together;
        this.listener = listener;
        least = Ui.dp(c, Swipe.LEAST_DP);
    }

    /** The present page stays when it is still there. @param pages one view for each card, in the same order */
    void set(List<WidgetCard> cards, List<? extends View> pages) {
        String before = id();
        endSlide();
        for (View v : this.pages) {
            if (!pages.contains(v)) removeView(v);
        }
        this.cards = cards;
        this.pages = pages;
        for (View v : pages) {
            if (v.getParent() == null) addView(v);
        }
        current = Math.max(0, find(before));
        arrange();
    }

    int count() {
        return cards.size();
    }

    int current() {
        return current;
    }

    /** The widget ID of the present page, "" without one. */
    String id() {
        return current < cards.size() ? cards.get(current).spec.id : "";
    }

    /** Whether this is the page that is seen, and it does not move. */
    boolean rests(WidgetCard c) {
        return !sliding && current < cards.size() && cards.get(current) == c;
    }

    private int find(String id) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).spec.id.equals(id)) return i;
        }
        return -1;
    }

    /** Without a slide, and without a word to turned(). @param ids widget IDs with spaces between them; none of these pages: the first */
    void page(String ids) {
        int wanted = 0;
        for (String id : ids.split(" ")) wanted = Math.max(wanted, find(id));
        if (wanted == current && !sliding) return;
        endSlide();
        current = wanted;
        arrange();
        listener.seenChanged();
    }

    /** To a page that the user has tapped. */
    void turn(int to) {
        if (to != current) turn(to, to > current ? 1 : -1);
    }

    /** @param side 1 when the new page comes from the right, -1 from the left */
    private void turn(int to, int side) {
        if (to >= cards.size()) return;
        endSlide();
        if (to == current) {
            listener.seenChanged();
            return;
        }
        View old = pages.get(current);
        View next = pages.get(to);
        current = to;
        sliding = true;
        listener.turned(id());
        listener.seenChanged();
        arrange();
        if (together) {
            old.setVisibility(VISIBLE);
            old.animate().translationX(-side * getWidth()).setDuration(SLIDE_MS).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> old.setVisibility(INVISIBLE));
        }
        next.setTranslationX(side * getWidth());
        next.animate().translationX(0).setDuration(SLIDE_MS).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    sliding = false;
                    listener.seenChanged();
                });
    }

    private void endSlide() {
        for (int i = 0; i < pages.size(); i++) {
            View v = pages.get(i);
            // Without its end action.
            v.animate().cancel();
            v.setTranslationX(0);
            if (i != current) v.setVisibility(INVISIBLE);
        }
        sliding = false;
    }

    private void arrange() {
        for (int i = 0; i < pages.size(); i++) pages.get(i).setVisibility(i == current ? VISIBLE : INVISIBLE);
        listener.pageChanged();
        // Android looks for the hole of a surface only during a layout.
        requestLayout();
    }

    /** @return true when this touch has just become a swipe, so that the card gets no tap */
    boolean follow(MotionEvent e) {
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
        int wide = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY);
        int high = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY);
        for (View v : pages) v.measure(wide, high);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (View v : pages) v.layout(0, 0, r - l, b - t);
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }
}
