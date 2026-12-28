/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.app.Activity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** A scrolling page made of headings, lines and buttons. */
abstract class ListPanel implements Panel {
    final Activity activity;
    final Core core;
    final Palette palette;
    final LinearLayout list;
    private final ScrollView scroll;

    ListPanel(Activity activity, Core core, Palette palette) {
        this.activity = activity;
        this.core = core;
        this.palette = palette;
        int gap = Ui.dp(activity, Ui.GAP);
        list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(gap, gap / 2, gap, gap);
        scroll = new ScrollView(activity);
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

    final void heading(CharSequence text) {
        TextView t = Ui.text(activity, palette.text, 22);
        t.setText(text);
        add(t, Ui.GAP);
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
        int pad = Ui.dp(activity, Ui.GAP);
        box.setPadding(pad, pad / 2, pad, pad / 2);
        box.setBackground(Ui.area(activity, palette.surface));
        TextView a = Ui.text(activity, titleColor, 20);
        a.setText(title);
        box.addView(a);
        TextView b = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        b.setText(text);
        box.addView(b);
        add(box, 6);
    }

    final void button(CharSequence label, boolean strong, Runnable onTap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(activity, Ui.GAP);
        list.addView(Ui.button(activity, palette, label, strong, onTap), lp);
    }

    final void add(View v, float topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(activity, topDp);
        list.addView(v, lp);
    }
}
