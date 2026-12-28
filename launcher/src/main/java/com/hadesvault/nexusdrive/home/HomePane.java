/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import java.util.Collections;
import java.util.List;

/** Puts strip, dock and cards at the places that HomePlan has worked out. */
final class HomePane extends ViewGroup {
    private final StripView strip;
    private final DockView dock;
    private final ScrollView scroll;
    private final Grid grid;
    private final WidgetDeck deck;
    private WidgetCard large;
    private List<WidgetCard> small = Collections.emptyList();
    /** Shown in place of the cards: safe mode, or no widget chosen. */
    private View notice;
    private boolean dockRight = true;
    private HomePlan plan;
    private int planWidth = -1;
    private int planHeight = -1;

    HomePane(Context c, StripView strip, DockView dock, WidgetDeck deck) {
        super(c);
        this.strip = strip;
        this.dock = dock;
        this.deck = deck;
        grid = new Grid(c);
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.addView(grid);
        scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> findVisible());
        addView(strip);
        addView(scroll);
        addView(dock);
    }

    /** Takes over the cards of the deck. Cards that are already here are not touched. */
    void arrange(boolean dockRight, View newNotice) {
        this.dockRight = dockRight;
        if (large != deck.large()) {
            if (large != null) removeView(large);
            large = deck.large();
            if (large != null) addView(large);
        }
        small = deck.small();
        for (int i = grid.getChildCount() - 1; i >= 0; i--) {
            if (!small.contains(grid.getChildAt(i))) grid.removeViewAt(i);
        }
        for (WidgetCard c : small) {
            if (c.getParent() == null) grid.addView(c);
        }
        if (notice != null) removeView(notice);
        notice = newNotice;
        if (notice != null) addView(notice);
        plan = null;
        grid.requestLayout();
        requestLayout();
    }

    void toTop() {
        scroll.smoothScrollTo(0, 0);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        if (plan == null || w != planWidth || h != planHeight) {
            plan = HomePlan.of(w, h, getResources().getDisplayMetrics().density, small.size(), large != null,
                    dockRight);
            planWidth = w;
            planHeight = h;
            dock.vertical(plan.landscape);
            grid.forceLayout();
            scroll.forceLayout();
        }
        size(strip, plan.strip);
        size(dock, plan.dock);
        if (large != null) size(large, plan.large);
        if (notice != null) size(notice, plan.content);
        scroll.setVisibility(plan.side == null ? GONE : VISIBLE);
        if (plan.side != null) size(scroll, plan.side);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        put(strip, plan.strip);
        put(dock, plan.dock);
        if (large != null) put(large, plan.large);
        if (notice != null) put(notice, plan.content);
        if (plan.side != null) put(scroll, plan.side);
        // Not now: showing a widget may ask for another layout.
        post(this::findVisible);
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }

    private void findVisible() {
        if (plan == null || plan.side == null || plan.small.length != small.size()) return;
        for (int i = 0; i < small.size(); i++) {
            deck.onScreen(small.get(i), plan.onScreen(i, scroll.getScrollY()));
        }
    }

    private static void size(View v, HomePlan.Box b) {
        v.measure(MeasureSpec.makeMeasureSpec(b.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(b.height, MeasureSpec.EXACTLY));
    }

    private static void put(View v, HomePlan.Box b) {
        v.layout(b.left, b.top, b.right(), b.bottom());
    }

    /** The small cards. */
    private final class Grid extends ViewGroup {
        Grid(Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), plan.gridHeight);
            for (int i = 0; i < small.size(); i++) size(small.get(i), plan.small[i]);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < small.size(); i++) put(small.get(i), plan.small[i]);
        }
    }
}
