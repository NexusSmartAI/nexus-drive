/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.radar.RadarNeeds;

import java.util.List;

/**
 * The first page: on one tile what Radar cannot do, with a picture, on the other what Android asks and why. Below them, always
 * in sight, the two keys. On a screen of 1280x720 everything fits without scrolling; on smaller ones the tiles scroll above
 * the keys.
 */
@SuppressLint("ViewConstructor")
final class WelcomeView extends LinearLayout {
    private static final int HEAD = 24, TITLE = 21, BUTTON = 26;
    /** From this size on, in dp, both tiles stand side by side. */
    private static final int TWO_WIDE = 1000;
    private static final int LARGE_HIGH = 680;

    private final Activity activity;
    private final Palette palette;

    /** @param missing permissions that Android will ask for */
    WelcomeView(Activity a, Palette p, List<String> missing, boolean homeApp, Runnable agree, Runnable skip) {
        super(a);
        activity = a;
        palette = p;
        setOrientation(VERTICAL);
        int gap = Ui.dp(a, Ui.GAP);
        setPadding(gap, gap, gap, gap);

        Configuration screen = a.getResources().getConfiguration();
        boolean wide = screen.screenWidthDp >= TWO_WIDE;
        boolean large = wide && screen.screenHeightDp >= LARGE_HIGH;
        View radar = radar(View360.present(a));
        View asks = asks(missing, homeApp);
        LinearLayout tiles = new LinearLayout(a);
        if (wide) {
            tiles.addView(tile(scroll(radar)), new LayoutParams(0, LayoutParams.MATCH_PARENT, 620));
            LayoutParams right = new LayoutParams(0, LayoutParams.MATCH_PARENT, 624);
            right.leftMargin = gap;
            tiles.addView(tile(scroll(asks)), right);
            addView(tiles, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        } else {
            tiles.setOrientation(VERTICAL);
            tiles.addView(tile(radar));
            LayoutParams under = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            under.topMargin = gap;
            tiles.addView(tile(asks), under);
            addView(scroll(tiles), new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        }

        LinearLayout keys = new LinearLayout(a);
        TextView go = Ui.button(a, p, a.getString(R.string.home_first_run_agree), true, agree);
        go.setBackground(Ui.key(a, p, p.main0, p.main1, Ui.RADIUS));
        go.setTextSize(large ? BUTTON : TITLE);
        go.setTypeface(medium());
        TextView no = Ui.button(a, p, a.getString(R.string.home_first_run_skip), false, skip);
        no.setBackground(Ui.key(a, p, p.mapKey0, p.mapKey1, Ui.RADIUS));
        no.setTextSize(large ? TITLE : Ui.TEXT_MIN);
        // At least, so that larger letters of the player get their room.
        go.setMinHeight(Ui.dp(a, large ? 100 : 72));
        no.setMinWidth(Ui.dp(a, large ? 172 : 120));
        keys.addView(go, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        LayoutParams small = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);
        small.leftMargin = gap;
        keys.addView(no, small);
        LayoutParams below = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        below.topMargin = gap;
        addView(keys, below);
    }

    /** What Radar cannot do. The picture takes the room that the words leave. */
    private View radar(boolean recorder) {
        LinearLayout l = column();
        StillView picture = new StillView(activity, Core.get(activity).exec(), palette, true);
        picture.setMinimumHeight(Ui.dp(activity, 140));
        picture.still(WelcomeArt::draw);
        l.addView(picture, new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(activity, 140), 1));
        add(l, text(R.string.home_first_run_radar, palette.accentText, HEAD), 8);
        add(l, title(R.string.home_first_run_aid), 6);
        add(l, text(R.string.home_first_run_aid_text, palette.textDim, Ui.TEXT_MIN), 0);
        add(l, title(R.string.home_first_run_look), 8);
        add(l, text(R.string.home_first_run_look_text, palette.textDim, Ui.TEXT_MIN), 0);
        // Without the player's own recorder there is much more to say about cameras. That stands here, below the warning.
        if (!recorder) {
            add(l, title(R.string.home_first_run_cameras), 8);
            add(l, text(R.string.home_first_run_cameras_text, palette.textDim, Ui.TEXT_MIN), 0);
        }
        return l;
    }

    /** Only what is still missing is named. */
    private View asks(List<String> missing, boolean homeApp) {
        boolean position = missing.contains(Manifest.permission.ACCESS_FINE_LOCATION)
                || missing.contains(Manifest.permission.ACCESS_COARSE_LOCATION);
        boolean files = missing.contains(RadarNeeds.FILES);
        boolean near = missing.contains(Manifest.permission.BLUETOOTH_CONNECT);
        boolean any = position || files || near || !homeApp;
        LinearLayout l = column();
        add(l, text(any ? R.string.home_first_run_asks : R.string.home_first_run_asks_nothing, palette.text, HEAD), 0);
        if (position) point(l, R.drawable.home_gps, R.string.home_first_run_position, R.string.home_first_run_position_text);
        // Android calls it like this in its own question.
        if (files) point(l, R.drawable.core_record,
                Build.VERSION.SDK_INT < 33 ? R.string.home_first_run_files : R.string.home_first_run_videos,
                Build.VERSION.SDK_INT < 34 ? R.string.home_first_run_files_text : R.string.home_first_run_videos_text);
        if (near) point(l, R.drawable.home_bluetooth, R.string.home_first_run_near, R.string.home_first_run_near_text);
        if (!homeApp) point(l, R.drawable.home_house, R.string.home_first_run_home, R.string.home_first_run_home_text);
        View line = new View(activity);
        line.setBackgroundColor(Palette.part(palette.text, 0.1f));
        LayoutParams thin = new LayoutParams(LayoutParams.MATCH_PARENT, Ui.dp(activity, 1));
        thin.topMargin = Ui.dp(activity, 12);
        l.addView(line, thin);
        // Radar reads the video of the player's own recorder and opens no camera.
        if (View360.present(activity)) {
            point(l, R.drawable.info_radar, R.string.home_first_run_reads, R.string.home_first_run_reads_text);
        }
        point(l, R.drawable.home_wifi, R.string.home_first_run_internet, R.string.home_first_run_internet_text);
        return l;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(VERTICAL);
        int side = Ui.dp(activity, 24);
        l.setPadding(side, side * 3 / 4, side, side * 3 / 4);
        return l;
    }

    private View tile(View content) {
        content.setBackground(Ui.tile(activity, palette));
        return content;
    }

    private View scroll(View content) {
        ScrollView s = new ScrollView(activity);
        s.setFillViewport(true);
        s.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return s;
    }

    private void point(LinearLayout to, int sign, int title, int text) {
        LinearLayout row = new LinearLayout(activity);
        ImageView picture = new ImageView(activity);
        picture.setImageResource(sign);
        picture.setImageTintList(ColorStateList.valueOf(palette.accentText));
        picture.setScaleType(ImageView.ScaleType.CENTER);
        picture.setBackground(Ui.area(activity, palette.soft, Ui.KEY_RADIUS));
        int size = Ui.dp(activity, 60);
        row.addView(picture, new LayoutParams(size, size));
        LinearLayout words = new LinearLayout(activity);
        words.setOrientation(VERTICAL);
        words.addView(title(title));
        words.addView(text(text, palette.textDim, Ui.TEXT_MIN));
        LayoutParams beside = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
        beside.leftMargin = Ui.dp(activity, 20);
        row.addView(words, beside);
        add(to, row, 12);
    }

    private TextView title(int text) {
        TextView t = text(text, palette.text, TITLE);
        t.setTypeface(medium());
        return t;
    }

    private static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    private TextView text(int text, int color, int size) {
        TextView t = Ui.text(activity, color, size);
        t.setText(text);
        t.setIncludeFontPadding(false);
        t.setLineSpacing(Ui.dp(activity, 2), 1);
        if (size == HEAD) {
            t.setTypeface(medium());
            if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        }
        return t;
    }

    private void add(LinearLayout to, View v, int above) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(activity, above);
        to.addView(v, lp);
    }
}
