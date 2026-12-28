/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** What stands in place of the widgets after repeated crashes. */
final class SafeModeCard {
    private SafeModeCard() {
    }

    static View create(Activity a, Palette p, Runnable restart) {
        int gap = Ui.dp(a, Ui.GAP);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(gap * 2, gap, gap * 2, gap);
        ImageView icon = new ImageView(a);
        icon.setImageResource(R.drawable.home_warning);
        icon.setImageTintList(ColorStateList.valueOf(p.warning));
        int size = Ui.dp(a, 48);
        box.addView(icon, new LinearLayout.LayoutParams(size, size));
        TextView title = Ui.text(a, p.text, 26);
        title.setText(R.string.home_safe_title);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView text = Ui.text(a, p.textDim, Ui.TEXT_MIN);
        text.setText(R.string.home_safe_text);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, gap / 2, 0, gap);
        box.addView(text);
        add(box, Ui.button(a, p, a.getString(R.string.home_safe_restart), true, restart));
        add(box, Ui.button(a, p, a.getString(R.string.home_diagnostics_title), false,
                () -> a.startActivity(new Intent(a, DiagnosticsActivity.class))));
        add(box, Ui.button(a, p, a.getString(R.string.home_android_settings), false,
                () -> HomeApps.openAndroidSettings(a)));
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setBackground(Ui.area(a, p.surface));
        scroll.addView(box);
        return scroll;
    }

    private static void add(LinearLayout box, View button) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(box.getContext(), 280),
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(box.getContext(), Ui.GAP);
        box.addView(button, lp);
    }
}
