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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cards as pages in one field, of which one is seen. A swipe to the side with one finger turns the page; the place around it
 * hands its touches to follow(). While a page moves no card counts as seen, so the widgets rest and the slide only moves
 * what is there already.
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
    private final PageState state = new PageState();

    Pages(Context c, boolean together, Listener listener) {
        super(c);
        this.together = together;
        this.listener = listener;
        least = Ui.dp(c, Swipe.LEAST_DP);
    }

    /** The present page stays when it is still there. @param pages one view for each card, in the same order */
    void set(List<WidgetCard> cards, List<? extends View> pages) {
        endSlide();
        for (View v : this.pages) {
            if (!pages.contains(v)) removeView(v);
        }
        this.cards = cards;
        this.pages = pages;
        for (View v : pages) {
            if (v.getParent() == null) addView(v);
        }
        List<String> ids = new ArrayList<>();
        for (WidgetCard c : cards) ids.add(c.spec.id);
        state.set(ids);
        arrange();
    }

    int current() {
        return state.current();
    }

    /** See PageState. */
    int next() {
        return state.next();
    }

    /** The widget ID of the present page, "" without one. */
    String id() {
        return state.id();
    }

    /** Whether this is the page that is seen, and it does not move. */
    boolean rests(WidgetCard c) {
        return state.rests(cards.indexOf(c));
    }

    /** Without a slide, and without a word to turned(). @param ids  see PageState */
    void page(String ids) {
        if (!state.page(ids)) return;
        endSlide();
        arrange();
        listener.seenChanged();
    }

    /** To a page that the user has tapped. */
    void turn(int to) {
        turn(to, to > state.current() ? 1 : -1);
    }

    /** @param side 1 when the new page comes from the right, -1 from the left */
    private void turn(int to, int side) {
        int before = state.current();
        if (!state.turn(to)) return;
        endSlide();
        View old = pages.get(before);
        View next = pages.get(to);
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
                    state.arrived();
                    listener.seenChanged();
                });
    }

    private void endSlide() {
        for (View v : pages) {
            // Without its end action.
            v.animate().cancel();
            v.setTranslationX(0);
        }
    }

    private void arrange() {
        for (int i = 0; i < pages.size(); i++) pages.get(i).setVisibility(i == state.current() ? VISIBLE : INVISIBLE);
        listener.pageChanged();
        // Android looks for the hole of a surface only during a layout.
        requestLayout();
    }

    /** @return true when this touch has just become a swipe, so that the card gets no tap */
    boolean follow(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                state.down(e.getX(), e.getY());
                return false;
            case MotionEvent.ACTION_POINTER_DOWN:
                state.secondFinger();
                return false;
            case MotionEvent.ACTION_MOVE:
                int direction = state.moved(e.getX(), e.getY(), least);
                if (direction == 0) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                // There are two pages, so a swipe to either side leads to the other one. Not in the middle of a touch event.
                post(() -> turn(state.next(), -direction));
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
