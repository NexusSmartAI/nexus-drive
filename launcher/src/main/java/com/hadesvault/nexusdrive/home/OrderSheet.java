/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A list to put in order with buttons, which is easier in a car than dragging. */
final class OrderSheet {
    private final Activity activity;
    private final Palette palette;
    private final Sheet sheet;
    private final List<String> ids;
    private final List<String> names;
    private final boolean canRemove;
    private final Consumer<List<String>> changed;

    /** @param changed gets the IDs after each change */
    OrderSheet(Activity a, Palette p, CharSequence title, List<String> ids, List<String> names, boolean canRemove,
               Consumer<List<String>> changed) {
        this.activity = a;
        this.palette = p;
        this.ids = new ArrayList<>(ids);
        this.names = new ArrayList<>(names);
        this.canRemove = canRemove;
        this.changed = changed;
        sheet = new Sheet(a, p, title);
        draw();
    }

    Sheet sheet() {
        return sheet;
    }

    private void draw() {
        LinearLayout body = sheet.body();
        body.removeAllViews();
        if (ids.isEmpty()) sheet.text(activity.getString(R.string.home_list_empty));
        for (int i = 0; i < ids.size(); i++) body.addView(row(i));
    }

    private View row(int at) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String name = names.get(at);
        TextView t = Ui.text(activity, palette.text, 20);
        t.setText(name);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(Ui.dp(activity, Ui.GAP), 0, Ui.dp(activity, Ui.GAP), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(button(R.drawable.home_up, R.string.home_move_up_name, name, at > 0, () -> move(at, -1)));
        row.addView(button(R.drawable.home_down, R.string.home_move_down_name, name, at < ids.size() - 1,
                () -> move(at, 1)));
        if (canRemove) {
            row.addView(button(R.drawable.home_remove, R.string.home_remove_name, name, true, () -> remove(at)));
        }
        return row;
    }

    private View button(int icon, int description, String name, boolean enabled, Runnable onTap) {
        View v = Ui.iconButton(activity, palette, icon, activity.getString(description, name), onTap);
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : 0.3f);
        return v;
    }

    private void move(int at, int step) {
        List<String> newIds = Favourites.moved(ids, at, step);
        List<String> newNames = Favourites.moved(names, at, step);
        update(newIds, newNames);
    }

    private void remove(int at) {
        List<String> newIds = new ArrayList<>(ids);
        List<String> newNames = new ArrayList<>(names);
        newIds.remove(at);
        newNames.remove(at);
        update(newIds, newNames);
    }

    private void update(List<String> newIds, List<String> newNames) {
        ids.clear();
        ids.addAll(newIds);
        names.clear();
        names.addAll(newNames);
        changed.accept(new ArrayList<>(ids));
        draw();
    }
}
