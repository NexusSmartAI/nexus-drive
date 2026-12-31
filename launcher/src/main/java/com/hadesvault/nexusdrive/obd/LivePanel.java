/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

import java.util.ArrayList;
import java.util.List;

/** All values the car offers, and the graph of the one that was tapped. */
final class LivePanel implements Panel {
    private static final class Tile {
        Metric metric;
        LinearLayout box;
        TextView figure;
        TextView unit;
    }

    /** Survives a rebuild of the page, not the process. */
    private static Metric chosen = Metric.ENGINE_SPEED;

    private final Activity activity;
    private final Core core;
    private final Palette palette;
    private final LinearLayout root;
    private final GraphView graph;
    private final LinearLayout grid;
    private final FrameLayout gridPlace;
    private final List<Tile> tiles = new ArrayList<>();
    private List<Metric> metrics = new ArrayList<>();
    private final int columns;

    LivePanel(Activity activity, Core core, Palette palette) {
        this.activity = activity;
        this.core = core;
        this.palette = palette;
        Configuration now = activity.getResources().getConfiguration();
        boolean wide = now.screenWidthDp > now.screenHeightDp;
        int gap = Ui.dp(activity, Ui.GAP);
        root = new LinearLayout(activity);
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.setPadding(gap, 0, gap, 0);

        graph = new GraphView(activity, palette);
        graph.setBackground(Ui.tile(activity, palette));
        LinearLayout.LayoutParams graphPlace = wide ? new LinearLayout.LayoutParams(0, -1, 2)
                : new LinearLayout.LayoutParams(-1, 0, 2);
        root.addView(graph, graphPlace);

        gridPlace = new FrameLayout(activity);
        grid = new LinearLayout(activity);
        grid.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(grid);
        gridPlace.addView(scroll);
        LinearLayout.LayoutParams lp = wide ? new LinearLayout.LayoutParams(0, -1, 3)
                : new LinearLayout.LayoutParams(-1, 0, 3);
        if (wide) lp.leftMargin = gap;
        else lp.topMargin = gap;
        root.addView(gridPlace, lp);
        int gridDp = wide ? now.screenWidthDp * 3 / 5 : now.screenWidthDp;
        columns = Math.max(1, Math.min(5, gridDp / 170));
    }

    @Override
    public View view() {
        return root;
    }

    @Override
    public void show() {
        ObdLink.get(core).focus(chosen);
    }

    @Override
    public void hide() {
        ObdLink.get(core).focus(null);
    }

    @Override
    public void refresh() {
        LinkBoard board = ObdLink.get(core).board();
        List<Metric> offered = board.metrics();
        if (!offered.equals(metrics) || tiles.isEmpty()) {
            metrics = offered;
            if (!metrics.isEmpty() && !metrics.contains(chosen)) choose(metrics.get(0));
            fill();
        }
        Units units = Units.of(core.settings());
        long now = Core.elapsed();
        for (Tile t : tiles) {
            double v = board.value(t.metric, now);
            set(t.figure, t.metric.format(v, units));
            int res = t.metric.unitRes(v, units);
            set(t.unit, res == 0 ? "" : activity.getString(res));
        }
        graph.update(chosen, board, units, now);
    }

    private static void set(TextView view, String text) {
        if (!text.contentEquals(view.getText())) view.setText(text);
    }

    private void fill() {
        grid.removeAllViews();
        tiles.clear();
        int gap = Ui.dp(activity, Ui.GAP);
        if (metrics.isEmpty()) {
            TextView hint = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
            hint.setText(R.string.obd_live_empty);
            hint.setBackground(Ui.tile(activity, palette));
            hint.setPadding(2 * gap, 2 * gap, 2 * gap, 2 * gap);
            grid.addView(hint, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < metrics.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(activity);
                grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            Tile t = tile(metrics.get(i));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(i % columns == 0 ? 0 : gap, 0, 0, gap);
            row.addView(t.box, lp);
            tiles.add(t);
        }
        for (int i = metrics.size(); i % columns != 0; i++) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1);
            lp.setMargins(i % columns == 0 ? 0 : gap, 0, 0, gap);
            row.addView(new View(activity), lp);
        }
        mark();
    }

    private Tile tile(Metric m) {
        Tile t = new Tile();
        t.metric = m;
        t.box = new LinearLayout(activity);
        t.box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, Ui.GAP);
        t.box.setPadding(pad * 4 / 3, pad, pad, pad);
        t.box.setMinimumHeight(Ui.dp(activity, Ui.TOUCH));
        TextView title = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        title.setText(m.titleRes);
        t.box.addView(title);
        LinearLayout line = new LinearLayout(activity);
        line.setGravity(Gravity.BOTTOM);
        t.figure = Ui.figure(activity, palette.text, 30);
        line.addView(t.figure);
        t.unit = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        t.unit.setPadding(pad / 2, 0, 0, 0);
        line.addView(t.unit);
        t.box.addView(line);
        t.box.setFocusable(true);
        t.box.setOnClickListener(v -> {
            choose(m);
            mark();
            refresh();
        });
        return t;
    }

    private void choose(Metric m) {
        chosen = m;
        ObdLink.get(core).focus(m);
    }

    private void mark() {
        for (Tile t : tiles) {
            boolean on = t.metric == chosen;
            t.box.setSelected(on);
            // A raised key among flat tiles, so that the choice can be told without its colour.
            t.box.setBackground(on ? Ui.key(activity, palette, palette.key0, palette.key1, Ui.RADIUS) : Ui.touchTile(activity, palette));
        }
    }
}
