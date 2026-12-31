/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.app.Activity;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.radar.RadarNeeds;

import java.util.List;

/**
 * The welcome page: what Android asks and why on one card, what Radar cannot do on the other. Below them, always in sight, the
 * one button. On a screen of 1280x720 everything fits without scrolling; on smaller ones the cards scroll above the button.
 */
final class WelcomeView extends LinearLayout {
    private static final int HEAD = 26, CARD = 21, BUTTON = 23, BUTTON_HEIGHT = 80;

    private final Activity activity;
    private final Palette palette;

    /** @param missing permissions that Android will ask for */
    WelcomeView(Activity a, Palette p, List<String> missing, boolean homeApp, Runnable agree, Runnable skip) {
        super(a);
        activity = a;
        palette = p;
        setOrientation(VERTICAL);
        int gap = Ui.dp(a, Ui.GAP);
        setPadding(gap * 3 / 2, 0, gap * 3 / 2, gap);

        TextView head = Ui.text(a, p.text, HEAD);
        head.setText(R.string.home_first_run_heading);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinHeight(Ui.dp(a, 52));
        if (android.os.Build.VERSION.SDK_INT >= 28) head.setAccessibilityHeading(true);
        addView(head);

        boolean wide = a.getResources().getConfiguration().screenWidthDp >= 840;
        LinearLayout cards = new LinearLayout(a);
        cards.setOrientation(wide ? HORIZONTAL : VERTICAL);
        card(cards, wide, false, asks(missing, homeApp));
        card(cards, wide, true, radar(View360.present(a)));
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.addView(cards, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout buttons = new LinearLayout(a);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView go = Ui.button(a, p, a.getString(R.string.home_first_run_agree), true, agree);
        go.setTextSize(BUTTON);
        go.setMinHeight(Ui.dp(a, BUTTON_HEIGHT));
        buttons.addView(go, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        TextView no = Ui.button(a, p, a.getString(R.string.home_first_run_skip), false, skip);
        LayoutParams small = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        small.leftMargin = gap;
        buttons.addView(no, small);
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.topMargin = gap;
        addView(buttons, below);
    }

    /** Only what is still missing is named. */
    private LinearLayout asks(List<String> missing, boolean homeApp) {
        boolean position = missing.contains(Manifest.permission.ACCESS_FINE_LOCATION)
                || missing.contains(Manifest.permission.ACCESS_COARSE_LOCATION);
        boolean files = missing.contains(RadarNeeds.FILES);
        boolean near = missing.contains(Manifest.permission.BLUETOOTH_CONNECT);
        boolean any = position || files || near || !homeApp;
        LinearLayout l = column(any ? R.string.home_first_run_asks : R.string.home_first_run_asks_nothing);
        if (position) point(l, R.string.home_first_run_position, R.string.home_first_run_position_text);
        // Android calls it like this in its own question.
        if (files) point(l, Build.VERSION.SDK_INT < 33 ? R.string.home_first_run_files : R.string.home_first_run_videos,
                Build.VERSION.SDK_INT < 34 ? R.string.home_first_run_files_text : R.string.home_first_run_videos_text);
        if (near) point(l, R.string.home_first_run_near, R.string.home_first_run_near_text);
        if (!homeApp) point(l, R.string.home_first_run_home, R.string.home_first_run_home_text);
        point(l, R.string.home_first_run_rest, R.string.home_first_run_rest_text);
        return l;
    }

    /** @param recorder Radar reads the video of the player's own recorder here, and opens no camera */
    private LinearLayout radar(boolean recorder) {
        LinearLayout l = column(R.string.home_first_run_radar);
        point(l, R.string.home_first_run_aid, R.string.home_first_run_aid_text);
        point(l, R.string.home_first_run_look, R.string.home_first_run_look_text);
        if (recorder) point(l, R.string.home_first_run_reads, R.string.home_first_run_reads_text);
        else point(l, R.string.home_first_run_cameras, R.string.home_first_run_cameras_text);
        return l;
    }

    private LinearLayout column(int title) {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(VERTICAL);
        int pad = Ui.dp(activity, 16);
        l.setPadding(pad, pad * 3 / 4, pad, pad);
        l.setBackground(Ui.area(activity, palette.surface));
        l.addView(text(title, palette.accentText, CARD));
        return l;
    }

    private void point(LinearLayout to, int title, int text) {
        TextView head = text(title, palette.text, Ui.TEXT_MIN + 1);
        head.setPadding(0, Ui.dp(activity, 12), 0, Ui.dp(activity, 2));
        to.addView(head);
        to.addView(text(text, palette.textDim, Ui.TEXT_MIN));
    }

    private TextView text(int text, int color, int size) {
        TextView t = Ui.text(activity, color, size);
        t.setText(text);
        return t;
    }

    private void card(LinearLayout to, boolean wide, boolean second, View card) {
        LayoutParams lp = wide ? new LayoutParams(0, LayoutParams.MATCH_PARENT, 1)
                : new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        int gap = second ? Ui.dp(activity, Ui.GAP) : 0;
        if (wide) lp.leftMargin = gap;
        else lp.topMargin = gap;
        to.addView(card, lp);
    }
}
