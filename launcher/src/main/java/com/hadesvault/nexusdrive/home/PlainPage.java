/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;

/**
 * The last way out, after safe mode has crashed too. Only views of Android in the look of its own dark theme: nothing of ours is
 * drawn here, because something of ours is what crashes.
 */
final class PlainPage {
    private PlainPage() {
    }

    static View create(Activity a, Runnable tryAgain) {
        float dp = a.getResources().getDisplayMetrics().density;
        int gap = Math.round(24 * dp);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(gap, gap, gap, gap);
        TextView text = new TextView(a);
        text.setText(R.string.home_plain_text);
        text.setTextSize(22);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 0, 0, gap);
        box.addView(text);
        add(box, dp, R.string.home_android_settings, () -> HomeApps.openAndroidSettings(a));
        add(box, dp, R.string.home_default_home, () -> HomeApps.openHomeChoice(a));
        add(box, dp, R.string.home_try_again, tryAgain);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.addView(box);
        return scroll;
    }

    private static void add(LinearLayout box, float dp, int words, Runnable onTap) {
        Button b = new Button(box.getContext());
        b.setText(words);
        b.setAllCaps(false);
        b.setTextSize(20);
        b.setMinHeight(Math.round(64 * dp));
        b.setOnClickListener(v -> onTap.run());
        box.addView(b, new LinearLayout.LayoutParams(Math.round(300 * dp), ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}
