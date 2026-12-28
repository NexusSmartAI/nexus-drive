/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.Collections;
import java.util.List;

/** Apps for the grid of the drawer or for a list. Loads only the icons that are on the screen. */
final class AppAdapter extends BaseAdapter {
    private final Core core;
    private final Palette palette;
    private final boolean grid;
    private List<AppEntry> apps = Collections.emptyList();

    AppAdapter(Core core, Palette palette, boolean grid) {
        this.core = core;
        this.palette = palette;
        this.grid = grid;
    }

    void set(List<AppEntry> apps) {
        this.apps = apps;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return apps.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return apps.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View old, ViewGroup parent) {
        Cell cell = old instanceof Cell ? (Cell) old : new Cell(parent.getContext());
        cell.bind(apps.get(position));
        return cell;
    }

    private final class Cell extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        private Cancel loading = Cancel.NONE;

        Cell(Context c) {
            super(c);
            int gap = Ui.dp(c, Ui.GAP);
            int size = Ui.dp(c, AppIcons.SIZE_DP);
            icon = new ImageView(c);
            label = Ui.text(c, palette.text, Ui.TEXT_MIN);
            label.setEllipsize(TextUtils.TruncateAt.END);
            if (grid) {
                setOrientation(VERTICAL);
                setGravity(Gravity.CENTER_HORIZONTAL);
                setPadding(gap / 3, gap, gap / 3, 0);
                label.setMaxLines(2);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                lp.topMargin = gap / 2;
                addView(icon, new LayoutParams(size, size));
                addView(label, lp);
                // One height for all, with room for two lines at the user's text size.
                int height = gap + size + gap + Math.round(Ui.sp(c, Ui.TEXT_MIN) * 2.6f);
                setLayoutParams(new AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, height));
            } else {
                setGravity(Gravity.CENTER_VERTICAL);
                setPadding(gap, gap / 2, gap, gap / 2);
                setMinimumHeight(Ui.dp(c, Ui.TOUCH));
                label.setSingleLine();
                LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
                lp.leftMargin = gap;
                addView(icon, new LayoutParams(size, size));
                addView(label, lp);
            }
        }

        void bind(AppEntry app) {
            label.setText(app.label);
            loading.cancel();
            loading = AppIcons.into(icon, app.component, core, palette);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            // Scrolled away before the icon was there: give the place in the queue back.
            loading.cancel();
        }
    }
}
