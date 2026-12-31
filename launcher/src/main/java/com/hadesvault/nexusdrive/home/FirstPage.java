/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.PageHead;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.SettingsTile;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.TileArt;
import com.hadesvault.nexusdrive.home.HomePlan.Box;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The first page of the settings: what is used often, as large tiles with a drawing, and one line that leads to all the rest.
 * It scrolls only on a screen that is too small; then the tiles are in a picture of their own that moves with them.
 */
@SuppressLint("ViewConstructor")
final class FirstPage extends ViewGroup {
    static final String SOUND = "sound";
    static final String THEME = "theme";
    static final String INTERNET = "internet";
    static final String PLAYER = "player";

    private final Palette palette;
    private final PageHead head;
    private final StillView ground;
    private final StillView moving;
    private final ScrollView scroll;
    private final Grid grid;
    private final TileView more;
    private final TileView finish;
    private final int[] corner = new int[2];
    private List<SettingsTile> tiles = Collections.emptyList();
    private final List<TileView> views = new ArrayList<>();
    private boolean setUp;
    private FirstPlan plan;
    private FirstStill baked;

    /** @param ground the picture behind the whole screen */
    FirstPage(Context c, Exec exec, Palette p, PageHead head, StillView ground, Runnable onMore, Runnable onFinish) {
        super(c);
        palette = p;
        this.head = head;
        this.ground = ground;
        moving = new StillView(c, exec, p, true);
        grid = new Grid(c);
        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(grid);
        addView(scroll);
        addView(head);
        more = new TileView(c, p, TileView.Kind.LINE, R.drawable.core_more);
        more.words(c.getString(R.string.home_more), c.getString(R.string.home_more_note));
        more.tap(onMore);
        finish = new TileView(c, p, TileView.Kind.MAIN, R.drawable.core_more);
        finish.words(c.getString(R.string.home_tile_finish), null);
        finish.tap(onFinish);
        grid.addView(more);
        grid.addView(finish);
    }

    /**
     * Shows the tiles as they are now. Views stay when only a word or a choice is new, so that a finger on them is not lost.
     *
     * @param now   the tiles of the sections, sound, theme, and the three keys
     * @param setUp whether the set-up is still open
     */
    void show(List<SettingsTile> now, boolean setUp) {
        boolean same = setUp == this.setUp && now.size() == tiles.size();
        for (int i = 0; same && i < now.size(); i++) same = alike(now.get(i), tiles.get(i));
        tiles = new ArrayList<>(now);
        this.setUp = setUp;
        if (!same) {
            for (TileView v : views) grid.removeView(v);
            views.clear();
            int at = 0;
            for (SettingsTile t : tiles) {
                int arrow = !t.answers.isEmpty() || t.tap == null ? 0 : t.id.equals(PLAYER) ? R.drawable.core_out : R.drawable.core_more;
                TileView v = new TileView(getContext(), palette, t.id.equals(THEME) ? TileView.Kind.THEME : TileView.Kind.TILE, arrow);
                views.add(v);
                // Before the last line, for the order in which a remote control or a spoken page goes through.
                grid.addView(v, ++at);
            }
            plan = null;
            grid.requestLayout();
            requestLayout();
        }
        for (int i = 0; i < views.size(); i++) views.get(i).show(tiles.get(i));
        if (same && plan != null) bake();
    }

    /** What a tile says to somebody who cannot see it, besides its name. */
    void spoken(String id, String state) {
        for (int i = 0; i < views.size(); i++) {
            SettingsTile t = tiles.get(i);
            if (t.id.equals(id)) {
                views.get(i).setContentDescription(getContext().getString(R.string.home_tile_spoken, getContext().getString(t.titleRes), state));
            }
        }
    }

    private static boolean alike(SettingsTile a, SettingsTile b) {
        return a.id.equals(b.id) && a.columns == b.columns && a.answers.size() == b.answers.size()
                && (a.note == null) == (b.note == null)
                && (a.tap == null) == (b.tap == null);
    }

    private void bake() {
        getLocationInWindow(corner);
        FirstStill s = plan.scrolls ? new FirstStill(0, -above()) : new FirstStill(corner[0], corner[1]);
        boolean[] note = new boolean[tiles.size()];
        for (int i = 0; i < note.length; i++) {
            SettingsTile t = tiles.get(i);
            note[i] = t.answers.isEmpty() && t.note != null && t.note.length() > 0;
        }
        note = plan.noted(note);
        for (int i = 0; i < tiles.size(); i++) {
            SettingsTile t = tiles.get(i);
            views.get(i).high(note[i]);
            FirstStill.Kind kind = t.id.equals(THEME) ? FirstStill.Kind.THEME
                    : t.answers.isEmpty() ? FirstStill.Kind.KEY : FirstStill.Kind.ANSWERS;
            s.add(plan.tiles.get(i), kind, t.picture instanceof TileArt ? (TileArt) t.picture : null, note[i], t.columns);
        }
        s.add(plan.more, FirstStill.Kind.LINE, null, false, 1);
        if (plan.finish != null) s.add(plan.finish, FirstStill.Kind.MAIN, null, false, 1);
        if (s.same(baked)) return;
        baked = s;
        moving.setVisibility(plan.scrolls ? VISIBLE : GONE);
        if (plan.scrolls) {
            ground.still((m, w, h) -> { });
            moving.still(s);
        } else {
            ground.still(s);
        }
    }

    int place() {
        return scroll.getScrollY();
    }

    void place(int y) {
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        head.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        if (plan == null || w != grid.width || h != grid.screen) {
            grid.width = w;
            grid.screen = h;
            int[] extra = new int[Math.max(0, tiles.size() - 4)];
            for (int i = 0; i < extra.length; i++) extra[i] = tiles.get(i).columns;
            plan = FirstPlan.of(w, h, getResources().getDisplayMetrics().density, extra, setUp);
            grid.forceLayout();
            scroll.forceLayout();
        }
        scroll.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h - above(), MeasureSpec.EXACTLY));
    }

    /** While it scrolls, the tiles pass below the head and not behind it. */
    private int above() {
        return plan.scrolls ? head.getMeasuredHeight() : 0;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        head.layout(0, 0, r - l, head.getMeasuredHeight());
        scroll.layout(0, above(), r - l, b - t);
        bake();
    }

    @Override
    public boolean shouldDelayChildPressedState() {
        return false;
    }

    /** All tiles, in the measures of the plan. */
    private final class Grid extends ViewGroup {
        int width;
        int screen;

        Grid(Context c) {
            super(c);
            addView(moving);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(width, plan.height - above());
            moving.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(plan.scrolls ? getMeasuredHeight() : 0, MeasureSpec.EXACTLY));
            for (int i = 0; i < views.size(); i++) size(views.get(i), plan.tiles.get(i));
            size(more, plan.more);
            finish.setVisibility(plan.finish == null ? GONE : VISIBLE);
            if (plan.finish != null) size(finish, plan.finish);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            moving.layout(0, 0, width, moving.getMeasuredHeight());
            for (int i = 0; i < views.size(); i++) put(views.get(i), plan.tiles.get(i));
            put(more, plan.more);
            if (plan.finish != null) put(finish, plan.finish);
        }

        private void size(View v, Box b) {
            v.measure(MeasureSpec.makeMeasureSpec(b.width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(b.height, MeasureSpec.EXACTLY));
        }

        private void put(View v, Box b) {
            v.layout(b.left, b.top - above(), b.right(), b.bottom() - above());
        }

        @Override
        public boolean shouldDelayChildPressedState() {
            return false;
        }
    }
}
