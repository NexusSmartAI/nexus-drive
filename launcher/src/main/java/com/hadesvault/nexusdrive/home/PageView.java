/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** A simple reading page: heading, back arrow, texts and buttons in one column of a comfortable width. */
final class PageView extends LinearLayout {
    private final Activity activity;
    private final Palette palette;
    private final LinearLayout body;

    PageView(Activity a, Palette p, CharSequence title, boolean back) {
        super(a);
        activity = a;
        palette = p;
        setOrientation(VERTICAL);
        int gap = Ui.dp(a, Ui.GAP);
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinimumHeight(Ui.dp(a, Ui.TOUCH));
        head.setPadding(gap, 0, gap, 0);
        if (back) head.addView(Ui.iconButton(a, p, R.drawable.home_back, a.getString(R.string.home_back), a::finish));
        TextView t = Ui.text(a, p.text, 26);
        t.setText(title);
        t.setPadding(gap / 2, 0, 0, 0);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        head.addView(t);
        addView(head);
        body = new LinearLayout(a);
        body.setOrientation(VERTICAL);
        body.setPadding(gap * 3 / 2, 0, gap * 3 / 2, gap * 2);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }

    TextView heading(CharSequence s) {
        return add(Ui.text(activity, palette.text, 22), s, 18);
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

    /** @param width in pixels, or a LayoutParams constant */
    void view(View v, int topDp, int width) {
        LayoutParams lp = new LayoutParams(width, LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(activity, topDp);
        body.addView(v, lp);
    }
}
