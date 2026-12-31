/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Puts top bar, dock and cards at the places that HomePlan has worked out, tells the deck which cards can be seen, and has
 * their tiles drawn into the picture behind the screen.
 */
final class HomePane extends ViewGroup {
    /** How far a shadow reaches, in dp. */
    private static final int SHADOW = 44;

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
    /** Where the tiles are drawn: behind the whole window, and in the grid when the cards scroll. */
    private final StillView moving;
    private StillView ground;
    private int planWidth = -1;
    private int planHeight = -1;
    /** The one that the picture shows. */
    private HomePlan baked;
    private final int[] corner = new int[2];

    /** @param turned gets the widget ID of a page that the user has chosen */
    HomePane(Context c, Palette p, StripView strip, DockView dock, WidgetDeck deck, Consumer<String> turned) {
        super(c);
        this.strip = strip;
        this.dock = dock;
        this.deck = deck;
        moving = new StillView(c, Core.get(c).exec(), p, true);
        big = new BigPlace(c, p, this::findVisible, turned);
        grid = new Grid(c);
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.addView(grid);
        scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> findVisible());
        addView(scroll);
        // Above the cards, because the ring of the speed reaches up into it.
        addView(strip);
        addView(dock);
    }

    /** Must be called before the first layout. */
    void ground(StillView v) {
        ground = v;
    }

    /** The widget of this card has drawn something new into the picture. */
    void stillChanged(WidgetCard card) {
        if (plan == null) return;
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            // The big place draws for its pages.
            if (e.getKey() == Place.BIG || !e.getValue().contains(card)) continue;
            HomePlan.Box b = plan.box(e.getKey());
            int around = Ui.dp(getContext(), SHADOW);
            Rect part = new Rect(b.left - around, b.top - around, b.right() + around, b.bottom() + around);
            if (!plan.scrolls()) part.offset(insetX() + plan.content.left, insetY() + plan.content.top);
            bake(part);
        }
    }

    /** Orders the picture with all tiles. @param part  what has changed, or null for all */
    private void bake(Rect part) {
        if (plan == null || ground == null) return;
        float radius = Ui.dp(getContext(), Ui.RADIUS);
        HomeStill fixed = new HomeStill(insetX(), insetY());
        fixed.tile(plan.rail, radius, null);
        boolean scrolls = plan.scrolls() && notice == null;
        HomeStill tiles = scrolls ? new HomeStill(0, 0)
                : new HomeStill(insetX() + plan.content.left, insetY() + plan.content.top);
        if (notice == null) tiles(tiles, radius);
        else tiles.tile(new HomePlan.Box(0, 0, plan.content.width, plan.content.height), radius, null);
        moving.setVisibility(scrolls ? VISIBLE : GONE);
        if (scrolls) {
            if (part == null) ground.still(fixed);
            moving.still(tiles, part);
        } else {
            ground.still((m, w, h) -> {
                fixed.draw(m, w, h);
                tiles.draw(m, w, h);
            }, part);
        }
    }

    private void tiles(HomeStill out, float radius) {
        if (plan.front != null) out.tile(plan.front, radius, null);
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            Place place = e.getKey();
            Still art = place == Place.BIG ? big.still() : e.getValue().get(0).still;
            if (plan.ownTile(place)) out.tile(plan.box(place), radius, art);
            else out.art(plan.box(place), art);
        }
    }

    /** The picture covers the whole window, but this view begins below the bars. */
    private int insetX() {
        getLocationInWindow(corner);
        return corner[0];
    }

    private int insetY() {
        getLocationInWindow(corner);
        return corner[1];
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
            View v = grid.getChildAt(i);
            if (v != moving && !views.containsValue(v)) grid.removeViewAt(i);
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
        moving.palette(p);
        bake(null);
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
        size(notice == null ? scroll : notice, notice == null ? window() : plan.content);
    }

    /** The view with the cards. When nothing scrolls it begins at the upper edge, to have room for the ring of the speed. */
    private HomePlan.Box window() {
        HomePlan.Box b = plan.content;
        return plan.scrolls() ? b : new HomePlan.Box(b.left, 0, b.width, b.bottom());
    }

    /** From the upper edge of the grid to the cards. */
    private int above() {
        return plan.scrolls() ? 0 : plan.content.top;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        put(strip, plan.strip);
        put(dock, plan.dock);
        put(notice == null ? scroll : notice, notice == null ? window() : plan.content);
        if (plan != baked || changed) {
            baked = plan;
            bake(null);
        }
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
            addView(moving);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), above() + plan.gridHeight);
            moving.measure(widthSpec, MeasureSpec.makeMeasureSpec(plan.gridHeight, MeasureSpec.EXACTLY));
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box b = plan.box(e.getKey());
                if (b != null) size(e.getValue(), b);
            }
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            moving.layout(0, 0, r - l, b - t);
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box box = plan.box(e.getKey());
                if (box != null) e.getValue().layout(box.left, box.top + above(), box.right(), box.bottom() + above());
            }
        }

        @Override
        public boolean shouldDelayChildPressedState() {
            return false;
        }
    }
}
