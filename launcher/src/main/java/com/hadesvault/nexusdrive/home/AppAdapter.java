/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.Collections;
import java.util.List;

/** Apps for the grid of the drawer or for a list. Loads only the icons that are on the screen. */
final class AppAdapter extends BaseAdapter {
    /** In the grid, in dp. */
    private static final int ICON = 76;
    private static final int NAME = 19;
    private final Core core;
    private final Palette palette;
    private final boolean grid;
    private List<AppEntry> apps = Collections.emptyList();
    /** Stands after the apps and has a sign of its own; null for nothing. */
    private String last;
    /** Of the grid, in pixels. */
    private int row;

    AppAdapter(Core core, Palette palette, boolean grid) {
        this.core = core;
        this.palette = palette;
        this.grid = grid;
    }

    void set(List<AppEntry> apps) {
        set(apps, null);
    }

    /** @param last the text of an entry after the apps, or null */
    void set(List<AppEntry> apps, String last) {
        this.apps = apps;
        this.last = last;
        notifyDataSetChanged();
    }

    void row(int height) {
        if (row == height) return;
        row = height;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return apps.size() + (last == null ? 0 : 1);
    }

    /** Null for the entry after the apps. */
    @Override
    public AppEntry getItem(int position) {
        return position < apps.size() ? apps.get(position) : null;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View old, ViewGroup parent) {
        Cell cell = old instanceof Cell ? (Cell) old : new Cell(parent.getContext());
        cell.bind(getItem(position));
        return cell;
    }

    private final class Cell extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        private Cancel loading = Cancel.NONE;

        Cell(Context c) {
            super(c);
            int gap = Ui.dp(c, Ui.GAP);
            int size = Ui.dp(c, grid ? ICON : AppIcons.SIZE_DP);
            icon = new ImageView(c);
            label = Ui.text(c, palette.text, grid ? NAME : Ui.TEXT_MIN);
            label.setSingleLine();
            label.setEllipsize(TextUtils.TruncateAt.END);
            if (grid) {
                setOrientation(VERTICAL);
                setGravity(Gravity.CENTER_HORIZONTAL);
                setPadding(gap / 2, gap, gap / 2, 0);
                label.setGravity(Gravity.CENTER_HORIZONTAL);
                LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                lp.topMargin = gap * 2 / 3;
                addView(icon, new LayoutParams(size, size));
                addView(label, lp);
            } else {
                setGravity(Gravity.CENTER_VERTICAL);
                setPadding(gap, gap / 2, gap, gap / 2);
                setMinimumHeight(Ui.dp(c, Ui.TOUCH));
                LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1);
                lp.leftMargin = gap;
                addView(icon, new LayoutParams(size, size));
                addView(label, lp);
            }
        }

        void bind(AppEntry app) {
            loading.cancel();
            if (grid && (getLayoutParams() == null || getLayoutParams().height != row)) {
                setLayoutParams(new AbsListView.LayoutParams(LayoutParams.MATCH_PARENT, row));
            }
            label.setText(app == null ? last : app.label);
            icon.setBackground(app == null ? Ui.area(getContext(), palette.soft, 18) : null);
            icon.setScaleType(app == null ? ImageView.ScaleType.CENTER : ImageView.ScaleType.FIT_CENTER);
            if (app == null) {
                icon.setImageResource(R.drawable.home_hide);
                icon.setImageTintList(ColorStateList.valueOf(palette.textDim));
                return;
            }
            loading = AppIcons.into(icon, app.component, core, palette, grid ? ICON : AppIcons.SIZE_DP);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            // Scrolled away before the icon was there: give the place in the queue back.
            loading.cancel();
        }
    }
}
