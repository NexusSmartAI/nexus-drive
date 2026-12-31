/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.List;

/** A panel above the screen for menus, choices and questions. Build it, then call show(). */
final class Sheet {
    private static final List<Sheet> OPEN = new ArrayList<>();

    private final Activity activity;
    private final Palette palette;
    private final Dialog dialog;
    private final LinearLayout frame;
    private final LinearLayout body;
    private final ScrollView scroll;
    private LinearLayout buttons;
    private Runnable gone = () -> { };

    Sheet(Activity activity, Palette p, CharSequence title) {
        this.activity = activity;
        this.palette = p;
        dialog = new Dialog(activity, android.R.style.Theme_Material_Dialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        frame = column();
        // Opaque in every theme, because words of the page lie behind it.
        GradientDrawable face = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{p.tile0, p.tile1});
        face.setCornerRadius(Ui.dp(activity, Ui.RADIUS));
        face.setStroke(Ui.dp(activity, 1), 0x2EFFFFFF);
        frame.setBackground(face);
        int pad = Ui.dp(activity, Ui.GAP);
        frame.setPadding(pad, pad, pad, pad);
        TextView head = Ui.text(activity, p.text, 22);
        head.setText(title);
        head.setPadding(pad, pad / 2, pad, pad);
        if (android.os.Build.VERSION.SDK_INT >= 28) head.setAccessibilityHeading(true);
        frame.addView(head);
        body = column();
        scroll = new ScrollView(activity);
        scroll.addView(body);
        frame.addView(scroll, flexible());
    }

    /** Adds plain text. */
    Sheet text(CharSequence text) {
        TextView t = Ui.text(activity, palette.textDim, Ui.TEXT_MIN);
        t.setText(text);
        int pad = Ui.dp(activity, Ui.GAP);
        t.setPadding(pad, 0, pad, pad);
        body.addView(t);
        return this;
    }

    /** Adds one line to tap; it closes the sheet. */
    Sheet action(int iconRes, CharSequence label, Runnable onTap) {
        body.addView(line(iconRes, palette.text, label, () -> {
            close();
            onTap.run();
        }));
        return this;
    }

    /** Adds one of several values. The chosen one has a tick. dot: colour to show, or 0. */
    void option(CharSequence label, boolean chosen, int dot, Runnable onTap) {
        LinearLayout row = line(chosen ? R.drawable.home_check : 0, palette.accentText, label, () -> {
            close();
            onTap.run();
        });
        if (dot != 0) {
            View v = new View(activity);
            v.setBackground(Ui.area(activity, dot));
            int size = Ui.dp(activity, 32);
            row.addView(v, new LinearLayout.LayoutParams(size, size));
        }
        row.setSelected(chosen);
        body.addView(row);
    }

    /** For content of its own; it goes below what is already there. */
    LinearLayout body() {
        return body;
    }

    /** Replaces the scrolling body, for a view that scrolls by itself. */
    void content(View view) {
        frame.removeView(scroll);
        frame.addView(view, 1, flexible());
    }

    /** Adds a button at the bottom. close: whether it closes the sheet before it acts. */
    Sheet button(CharSequence label, boolean strong, boolean close, Runnable onTap) {
        if (buttons == null) {
            buttons = new LinearLayout(activity);
            buttons.setGravity(Gravity.END);
            buttons.setPadding(0, Ui.dp(activity, Ui.GAP), 0, 0);
            frame.addView(buttons);
        }
        View b = Ui.button(activity, palette, label, strong, () -> {
            if (close) close();
            onTap.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(activity, Ui.GAP);
        buttons.addView(b, lp);
        return this;
    }

    /** Runs when the sheet has closed, however that came. */
    Sheet gone(Runnable r) {
        gone = r;
        return this;
    }

    void show() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        // Never from edge to edge, so that it is always seen as something that lies above the page.
        FrameLayout air = new FrameLayout(activity);
        air.setPadding(0, Ui.dp(activity, Ui.GAP), 0, Ui.dp(activity, Ui.GAP));
        air.addView(frame);
        dialog.setContentView(air);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnDismissListener(d -> {
            OPEN.remove(this);
            gone.run();
        });
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setElevation(0);
            w.setDimAmount(0.55f);
            int screen = activity.getResources().getDisplayMetrics().widthPixels;
            w.setLayout(Math.min(Ui.dp(activity, 560), screen * 92 / 100), WindowManager.LayoutParams.WRAP_CONTENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        OPEN.add(this);
        showLikeActivity(w);
    }

    /** Above a screen without system bars the sheet hides them too; otherwise they would push all cards aside. */
    @SuppressWarnings("deprecation")
    private void showLikeActivity(Window w) {
        int bars = activity.getWindow().getDecorView().getSystemUiVisibility();
        if (w == null || (bars & View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0) {
            dialog.show();
            return;
        }
        // Android shows the bars as soon as a window without these flags gets the focus.
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        w.getDecorView().setSystemUiVisibility(bars);
        dialog.show();
        w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
    }

    void close() {
        dialog.dismiss();
    }

    /** Call it before an activity goes away. */
    static void closeAll(Activity activity) {
        for (Sheet s : new ArrayList<>(OPEN)) {
            if (s.activity == activity) s.close();
        }
    }

    private LinearLayout line(int iconRes, int iconColor, CharSequence label, Runnable onTap) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(activity, Ui.TOUCH));
        int pad = Ui.dp(activity, Ui.GAP);
        row.setPadding(pad, 0, pad, 0);
        row.setBackground(Ui.touchArea(activity, 0, palette.text));
        row.setFocusable(true);
        row.setOnClickListener(v -> onTap.run());
        ImageView icon = new ImageView(activity);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        if (iconRes != 0) icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(iconColor));
        int size = Ui.dp(activity, 40);
        row.addView(icon, new LinearLayout.LayoutParams(size, size));
        TextView t = Ui.text(activity, palette.text, 20);
        t.setText(label);
        t.setPadding(pad, 0, pad, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private static LinearLayout.LayoutParams flexible() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
    }
}
