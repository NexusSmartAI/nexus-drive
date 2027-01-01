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

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.MapKeySide;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Reversing;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.core.WidgetSpec;
import com.hadesvault.nexusdrive.home.HomePlan.Place;
import com.hadesvault.radar.client.RadarContract;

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
    /** Room that the plate of a warning leaves free on the map, in dp: at the side with its keys, at the other, below. */
    private static final int MAP_KEYS = 84;
    private static final int MAP_EDGE = 10;
    private static final int PLATE_ABOVE = 44;
    /** Above the wide key at the lower edge. */
    private static final int PLATE_ABOVE_KEY = 84;
    /** In a low map every bit of room counts; the credit stays free. */
    private static final int PLATE_ABOVE_LOW = 36;
    private static final int LOW_MAP = 314;

    private final StripView strip;
    private final DockView dock;
    private final ScrollView scroll;
    private final Grid grid;
    private final WidgetDeck deck;
    private final BigPlace big;
    private final SidePlace side;
    private final Consumer<String> turned;
    private final Veil veil;
    private final WarnPlate plate;
    private Cancel news = Cancel.NONE;
    /** The list of all apps lies over the cards; only the menu stays. */
    private boolean drawer;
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
    /** The picture shows the menu with the list of all apps open. */
    private boolean railOpen;
    private final int[] corner = new int[2];

    /** @param turned gets the widget IDs of the present pages after the user has chosen one; see PageMemory */
    HomePane(Context c, Palette p, StripView strip, DockView dock, WidgetDeck deck, Consumer<String> turned) {
        super(c);
        this.strip = strip;
        this.dock = dock;
        this.deck = deck;
        moving = new StillView(c, Core.get(c).exec(), p, true);
        this.turned = turned;
        big = new BigPlace(c, p, this::findVisible, id -> tell());
        side = new SidePlace(c, p, this::findVisible, id -> tell());
        veil = new Veil(c, p);
        plate = new WarnPlate(c, p, this::toRadar);
        grid = new Grid(c);
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.addView(grid);
        scroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> findVisible());
        addView(scroll);
        addView(strip);
        addView(dock);
    }

    /** Follows the warnings of Radar while home can be seen. */
    void started(boolean on) {
        news.cancel();
        news = on ? Core.get(getContext()).radarNews().listen(this::warn) : Cancel.NONE;
        if (!on) return;
        side.wake();
        warn();
    }

    /** The dial of the speed follows by itself; here are the plate and the other tiles. */
    private void warn() {
        RadarNews n = Core.get(getContext()).radarNews();
        boolean lit = n.level() >= RadarContract.LEVEL_WARNING && notice == null;
        plate.set(n.side(), n.level() >= RadarContract.LEVEL_DANGER, lit && mapIsSeen() ? n.text() : "");
        // While reversing, the picture of the camera is what counts, so nothing gets darker.
        veil.on(lit && Reversing.now() != Reversing.State.YES);
    }

    private boolean mapIsSeen() {
        for (WidgetCard c : cards.getOrDefault(Place.BIG, Collections.emptyList())) {
            if (c.spec.id.equals(WidgetSpec.MAP) && big.rests(c)) return true;
        }
        return false;
    }

    private void toRadar() {
        big.page(WidgetSpec.RADAR);
        tell();
    }

    private void tell() {
        turned.accept((big.id() + " " + side.id()).trim());
    }

    /** Everything but the menu makes room for the list of all apps. */
    void drawer(boolean open) {
        if (drawer == open) return;
        drawer = open;
        dock.open(open);
        show();
        bake(railPart());
    }

    private void show() {
        strip.setVisibility(drawer ? INVISIBLE : VISIBLE);
        scroll.setVisibility(notice != null ? GONE : drawer ? INVISIBLE : VISIBLE);
        if (notice != null) notice.setVisibility(drawer ? INVISIBLE : VISIBLE);
    }

    /** From the edge of this view to where the list of all apps may begin and end: beside the menu. */
    Rect besideDock() {
        HomePlan.Box d = plan == null ? null : plan.dock;
        if (d == null) return new Rect();
        if (!plan.landscape) return new Rect(0, 0, 0, d.height);
        return d.left == 0 ? new Rect(d.width, 0, 0, 0) : new Rect(0, 0, d.width, 0);
    }

    /** Only the tile of the menu, for what lies beside it. */
    Still menuTile() {
        HomeStill s = new HomeStill(0, 0);
        if (plan != null) s.tile(plan.rail, Ui.dp(getContext(), Ui.RADIUS), null);
        return s;
    }

    private Rect railPart() {
        if (plan == null) return null;
        int around = Ui.dp(getContext(), SHADOW);
        HomePlan.Box b = plan.rail;
        Rect part = new Rect(b.left - around, b.top - around, b.right() + around, b.bottom() + around);
        part.offset(insetX(), insetY());
        return part;
    }

    /** Must be called before the first layout. */
    void ground(StillView v) {
        ground = v;
    }

    /** The widget of this card has drawn something new into the picture. */
    void stillChanged(WidgetCard card) {
        // It has pictures of its own, which do not wait for the plan.
        side.stillChanged(card);
        if (plan == null) return;
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            // The big place draws for its pages.
            if (e.getKey() == Place.BIG || e.getKey() == Place.SIDE || !e.getValue().contains(card)) continue;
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
        fixed.tile(plan.rail, radius, new RailStill(drawer));
        boolean scrolls = plan.scrolls() && notice == null;
        HomeStill tiles = scrolls ? new HomeStill(0, 0)
                : new HomeStill(insetX() + plan.content.left, insetY() + plan.content.top);
        if (notice == null) tiles(tiles, radius);
        else tiles.tile(new HomePlan.Box(0, 0, plan.content.width, plan.content.height), radius, null);
        moving.setVisibility(scrolls ? VISIBLE : GONE);
        if (scrolls) {
            // The cards scroll in a picture of their own; the menu is in the one behind the window.
            if (part == null || drawer != railOpen) ground.still(fixed);
            if (part == null || drawer == railOpen) moving.still(tiles, part);
        } else {
            ground.still((m, w, h) -> {
                fixed.draw(m, w, h);
                tiles.draw(m, w, h);
            }, part);
        }
        railOpen = drawer;
    }

    private void tiles(HomeStill out, float radius) {
        if (plan.front != null) out.tile(plan.front, radius, null);
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            Place place = e.getKey();
            Still art = place == Place.BIG ? big.still() : place == Place.SIDE ? side.still() : e.getValue().get(0).still;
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
     * @param window whether the side tile should have room for the window of the 360 app
     */
    void arrange(boolean dockRight, boolean window, View newNotice) {
        Map<Place, List<WidgetCard>> now = deck.cards();
        if (plan != null && now.equals(cards) && dockRight == this.dockRight && window == this.window
                && notice == null && newNotice == null) return;
        this.dockRight = dockRight;
        this.window = window;
        cards = now;
        views.clear();
        big.cards(cards.getOrDefault(Place.BIG, Collections.emptyList()), dockRight);
        side.cards(cards.getOrDefault(Place.SIDE, Collections.emptyList()));
        for (Map.Entry<Place, List<WidgetCard>> e : cards.entrySet()) {
            views.put(e.getKey(), e.getKey() == Place.BIG ? big : e.getKey() == Place.SIDE ? side : e.getValue().get(0));
        }
        for (int i = grid.getChildCount() - 1; i >= 0; i--) {
            View v = grid.getChildAt(i);
            if (v != moving && v != veil && v != plate && !views.containsValue(v)) grid.removeViewAt(i);
        }
        for (View v : views.values()) {
            // Below the plate and what makes the tiles darker.
            if (v.getParent() == null) grid.addView(v, grid.indexOfChild(veil));
        }
        if (notice != null) removeView(notice);
        notice = newNotice;
        if (notice != null) addView(notice);
        show();
        plan = null;
        grid.requestLayout();
        requestLayout();
    }

    void palette(Palette p) {
        big.palette(p);
        side.palette(p);
        moving.palette(p);
        veil.palette(p);
        plate.palette(p);
        bake(null);
    }

    /** Shows one page of each place at once. @param ids  as turned() got them; the first page where none of them stands */
    void page(String ids) {
        big.page(ids);
        side.page(ids);
    }

    /** The side tile has room for the window of the 360 app now. */
    boolean windowFits() {
        return plan != null && plan.windowFits;
    }

    void trim(int level) {
        moving.trim(level);
        side.trim(level);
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
            dock.place(plan.landscape, plan.rail, plan.dock);
            // The picture is drawn after this layout, so it has the line between two cards.
            side.beside(plan.sideBySide);
            placeWarnings();
            grid.forceLayout();
            scroll.forceLayout();
        }
        size(strip, plan.strip);
        size(dock, plan.dock);
        size(notice == null ? scroll : notice, plan.content);
    }

    /** Where the page of the big place lies, measured like the cards. */
    private HomePlan.Box page() {
        HomePlan.Box b = plan.box(Place.BIG);
        HomePlan.Box p = big.plan(b.width, b.height).page;
        return new HomePlan.Box(b.left + p.left, b.top + p.top, p.width, p.height);
    }

    /** The keys of the map are at the left edge of the page. */
    private boolean keysLeft(HomePlan.Box page) {
        return MapKeySide.left(plan.content.left + page.left, page.width, planWidth);
    }

    private void placeWarnings() {
        veil.over(plan.box(Place.OBD), plan.box(Place.SIDE));
        HomePlan.Box page = page();
        int free = Ui.dp(getContext(), keysLeft(page) ? MAP_KEYS : MAP_EDGE);
        plate.middle(page.width / 2f - free + Ui.dp(getContext(), WarnPlate.AROUND));
    }

    /** Over the lower end of the map, clear of its keys and of its credit. */
    private HomePlan.Box plateBox() {
        HomePlan.Box b = page();
        Context c = getContext();
        float dp = getResources().getDisplayMetrics().density;
        int around = Ui.dp(c, WarnPlate.AROUND);
        boolean keysLeft = keysLeft(b);
        int left = b.left + Ui.dp(c, keysLeft ? MAP_KEYS : MAP_EDGE) - around;
        int right = b.right() - Ui.dp(c, keysLeft ? MAP_EDGE : MAP_KEYS) + around;
        int above = MapKeySide.wideKey(b.width / dp, b.height / dp) ? PLATE_ABOVE_KEY
                : b.height < LOW_MAP * dp ? PLATE_ABOVE_LOW : PLATE_ABOVE;
        int bottom = b.bottom() - Ui.dp(c, above) + around;
        int height = Ui.dp(c, WarnPlate.HIGH) + 2 * around;
        return new HomePlan.Box(left, bottom - height, right - left, height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        put(strip, plan.strip);
        put(dock, plan.dock);
        put(notice == null ? scroll : notice, plan.content);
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
            for (WidgetCard c : e.getValue()) {
                boolean rests = e.getKey() == Place.BIG ? big.rests(c) : e.getKey() != Place.SIDE || side.rests(c);
                deck.onScreen(c, seen && rests);
            }
        }
        // The other page may be on the screen now.
        if (news != Cancel.NONE) warn();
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
            addView(veil);
            addView(plate);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), plan.gridHeight);
            // Without a height it holds no picture. Then the tiles are in the one behind the window.
            moving.measure(widthSpec, MeasureSpec.makeMeasureSpec(plan.scrolls() ? plan.gridHeight : 0, MeasureSpec.EXACTLY));
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box b = plan.box(e.getKey());
                if (b != null) size(e.getValue(), b);
            }
            size(veil, new HomePlan.Box(0, 0, getMeasuredWidth(), getMeasuredHeight()));
            size(plate, plateBox());
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            moving.layout(0, 0, r - l, moving.getMeasuredHeight());
            for (Map.Entry<Place, View> e : views.entrySet()) {
                HomePlan.Box box = plan.box(e.getKey());
                if (box != null) e.getValue().layout(box.left, box.top, box.right(), box.bottom());
            }
            veil.layout(0, 0, r - l, b - t);
            HomePlan.Box over = plateBox();
            plate.layout(over.left, over.top, over.right(), over.bottom());
        }

        @Override
        public boolean shouldDelayChildPressedState() {
            return false;
        }
    }
}
