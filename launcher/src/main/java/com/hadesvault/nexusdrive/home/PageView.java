/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.PageHead;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** A page to read: the head, and below it a tile for each heading with its texts and buttons. */
@SuppressLint("ViewConstructor")
final class PageView extends LinearLayout {
    private final Activity activity;
    private final Palette palette;
    private final LinearLayout body;
    /** The tile that is being filled, or null. */
    private LinearLayout tile;

    PageView(Activity a, Palette p, CharSequence title) {
        super(a);
        activity = a;
        palette = p;
        setOrientation(VERTICAL);
        addView(new PageHead(a, p, title, a.getString(R.string.home_back), a::finish));
        body = new LinearLayout(a);
        body.setOrientation(VERTICAL);
        int gap = Ui.dp(a, Ui.GAP);
        body.setPadding(gap, Ui.dp(a, FirstPlan.TOP - PageHead.HEIGHT), gap, 0);
        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }

    /** Begins a new tile. */
    TextView heading(CharSequence s) {
        begin();
        TextView t = Ui.text(activity, palette.text, 22);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return add(t, s, 0);
    }

    TextView text(CharSequence s) {
        return add(Ui.text(activity, palette.textDim, Ui.TEXT_MIN), s, 6);
    }

    private TextView add(TextView t, CharSequence s, int topDp) {
        t.setText(s);
        view(t, topDp, LayoutParams.MATCH_PARENT);
        return t;
    }

    TextView button(CharSequence label, boolean strong, Runnable onTap) {
        TextView b = Ui.button(activity, palette, label, strong, onTap);
        view(b, Ui.GAP, LayoutParams.WRAP_CONTENT);
        return b;
    }

    private void begin() {
        tile = new LinearLayout(activity);
        tile.setOrientation(VERTICAL);
        tile.setBackground(Ui.tile(activity, palette));
        int side = Ui.dp(activity, 22);
        int up = Ui.dp(activity, 16);
        tile.setPadding(side, up, side, up);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(activity, Ui.GAP);
        body.addView(tile, lp);
    }

    private void view(View v, int topDp, int width) {
        if (tile == null) begin();
        LayoutParams lp = new LayoutParams(width, LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(activity, topDp);
        tile.addView(v, lp);
    }
}
