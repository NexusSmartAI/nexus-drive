/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Puts top bar, dock and cards at the places that HomePlan has worked out, and tells the deck which cards can be seen. */
final class HomePane extends ViewGroup {
    private final StripView strip;
    private final DockView dock;
    private final ScrollView scroll;
    private final Grid grid;
    private final WidgetDeck deck;
    private final BigPlace big;
    private Map<Place, List<WidgetCard>> cards = Collections.emptyMap();
    /** What stands at each place: a card, or the big place with its pages. */
    private final Map<Place, View> views = new EnumMap<>(Place.class);
    /** Shown in place of the cards in safe mode. */
    private View notice;
    private boolean dockRight;
    private boolean window;
    private HomePlan plan;
    private int planWidth = -1;
    private int planHeight = -1;

    /** @param turned gets the widget ID of a page that the user has chosen */
    HomePane(Context c, Palette p, StripView strip, DockView dock, WidgetDeck deck, Consumer<String> turned) {
        super(c);
        this.strip = strip;
        this.dock = dock;
        this.deck = deck;
        big = new BigPlace(c, p, this::findVisible, turned);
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

    /**
     * Takes over the cards of the deck. Cards that are already here are not touched, and without a change there is no
     * new layout.
     *
     * @param window whether the camera card should have room for the window of the 360 app
     */
    void arrange(boolean dockRight, boolean window, View newNotice) {
        Map<Place, List<WidgetCard>> now = deck.cards();
        if (plan != null && now.equals(cards) && dockRight == this.dockRight && window == this.window
                && notice == null && newNotice == null) return;
        this.dockRight = dockRight;
        this.window = window;
        cards = now;
        views.clear();
        big.cards(cards.getOrDefault(Place.BIG, Collections.emptyList()));
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            views.put(e.getKey(), e.getKey() == Place.BIG ? big : e.getValue().get(0));
        }
        for (int i = grid.getChildCount() - 1; i >= 0; i--) {
            if (!views.containsValue(grid.getChildAt(i))) grid.removeViewAt(i);
        }
        for (View v : views.values()) {
            if (v.getParent() == null) grid.addView(v);
        }
        if (notice != null) removeView(notice);
        notice = newNotice;
        if (notice != null) addView(notice);
        plan = null;
        grid.requestLayout();
        requestLayout();
    }

    void palette(Palette p) {
        big.palette(p);
    }

    /** Shows a page of the big place at once, by its widget ID; an unknown one means the first. */
    void page(String id) {
        big.page(id);
    }

    /** The camera card has room for the window of the 360 app now. */
    boolean windowFits() {
        return plan != null && plan.windowFits;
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
            Set<Place> shown = EnumSet.noneOf(Place.class);
            shown.addAll(cards.keySet());
            plan = HomePlan.of(w, h, getResources().getDisplayMetrics().density, shown, dockRight,
                    window ? View360.WINDOW_WIDTH : 0, window ? View360.WINDOW_HEIGHT : 0);
            planWidth = w;
            planHeight = h;
            dock.vertical(plan.landscape);
            grid.forceLayout();
            scroll.forceLayout();
        }
        size(strip, plan.strip);
        size(dock, plan.dock);
        scroll.setVisibility(notice == null ? VISIBLE : GONE);
        size(notice == null ? scroll : notice, plan.content);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        put(strip, plan.strip);
        put(dock, plan.dock);
        put(notice == null ? scroll : notice, plan.content);
        // Not now: showing a widget may ask for another layout.
        post(this::findVisible);
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }

    private void findVisible() {
        if (plan == null) return;
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            boolean seen = plan.onScreen(e.getKey(), scroll.getScrollY());
            for (WidgetCard c : e.getValue()) deck.onScreen(c, seen && (e.getKey() != Place.BIG || big.rests(c)));
        }
    }

    private static void size(View v, HomePlan.Box b) {
        v.measure(MeasureSpec.makeMeasureSpec(b.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(b.height, MeasureSpec.EXACTLY));
    }

    private static void put(View v, HomePlan.Box b) {
        v.layout(b.left, b.top, b.right(), b.bottom());
    }

    /** The cards. It scrolls only on a screen that is too small for all of them. */
    private final class Grid extends ViewGroup {
        Grid(Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), plan.gridHeight);
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box b = plan.box(e.getKey());
                if (b != null) size(e.getValue(), b);
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box box = plan.box(e.getKey());
                if (box != null) put(e.getValue(), box);
            }
        }

        @Override
        public boolean shouldDelayChildPressedState() {
            return false;
        }
    }
}
