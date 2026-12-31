/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** A scrolling page: a tile for each heading, with its lines and buttons. */
abstract class ListPanel implements Panel {
    final Activity activity;
    final Core core;
    final Palette palette;
    final LinearLayout list;
    private final ScrollView scroll;
    /** The tile that is being filled, or null. */
    private LinearLayout tile;

    ListPanel(Activity activity, Core core, Palette palette) {
        this.activity = activity;
        this.core = core;
        this.palette = palette;
        int gap = Ui.dp(activity, Ui.GAP);
        list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(gap, 0, gap, 0);
        scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(list);
    }

    @Override
    public final View view() {
        return scroll;
    }

    final ObdLink link() {
        return ObdLink.get(core);
    }

    final String string(int res) {
        return activity.getString(res);
    }

    final void clear() {
        list.removeAllViews();
        tile = null;
    }

    private void begin() {
        tile = new LinearLayout(activity);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(Ui.tile(activity, palette));
        int side = Ui.dp(activity, 22);
        int up = Ui.dp(activity, 16);
        tile.setPadding(side, up, side, up);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(activity, Ui.GAP);
        list.addView(tile, lp);
    }

    /** Begins a new tile. */
    final void heading(CharSequence text) {
        begin();
        TextView t = Ui.text(activity, palette.text, 22);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        t.setText(text);
        add(t, 0);
    }

    final void line(CharSequence text) {
        TextView t = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        t.setText(text);
        add(t, 4);
    }

    /** A line with a name and what is known about it. */
    final void entry(CharSequence title, CharSequence text, int titleColor) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView a = Ui.text(activity, titleColor, 20);
        a.setText(title);
        box.addView(a);
        TextView b = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        b.setText(text);
        box.addView(b);
        add(box, Ui.GAP);
    }

    final void button(CharSequence label, boolean strong, Runnable onTap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(activity, Ui.GAP);
        if (tile == null) begin();
        tile.addView(Ui.button(activity, palette, label, strong, onTap), lp);
    }

    final void add(View v, float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(activity, topDp);
        if (tile == null) begin();
        tile.addView(v, lp);
    }
}
