/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** All apps, the favourites, and the settings: a rail in landscape, a bar in portrait. */
final class DockView extends LinearLayout {
    interface Actions {
        void openDrawer();

        void openSettings();

        void open(AppEntry app);

        void menu(AppEntry app);
    }

    private final Core core;
    private final Actions actions;
    private final List<Cancel> loading = new ArrayList<>();
    private final List<ImageView> icons = new ArrayList<>();
    private Palette palette;
    private List<AppEntry> apps = Collections.emptyList();
    /** The apps come from DockMemory. */
    private boolean remembered;
    private boolean built;

    DockView(Context c, Core core, Palette p, Actions actions) {
        super(c);
        this.core = core;
        this.palette = p;
        this.actions = actions;
        setGravity(Gravity.CENTER);
    }

    void palette(Palette p) {
        palette = p;
        build();
    }

    /**
     * Home calls this at each return, so nothing is built again for the same apps. The apps of a new look at the player are new
     * objects: then the icons may be new too.
     *
     * @param remembered they come from DockMemory, and the real ones will follow
     */
    void apps(List<AppEntry> list, boolean remembered) {
        boolean same = this.remembered ? DockMemory.same(list, apps) : list.equals(apps) && iconsShown();
        apps = list;
        this.remembered = remembered;
        // Before the first layout the direction is not known yet; vertical() builds then.
        if (built && !same) build();
    }

    /** False when an icon could not be read, for example for lack of memory: the next return to home tries it again. */
    private boolean iconsShown() {
        for (ImageView v : icons) {
            if (v.getImageTintList() != null) return false;
        }
        return true;
    }

    void vertical(boolean vertical) {
        int wanted = vertical ? VERTICAL : HORIZONTAL;
        if (built && getOrientation() == wanted) return;
        setOrientation(wanted);
        build();
    }

    private void build() {
        built = true;
        for (Cancel c : loading) c.cancel();
        loading.clear();
        icons.clear();
        removeAllViews();
        Context c = getContext();
        boolean vertical = getOrientation() == VERTICAL;
        int touch = Ui.dp(c, Ui.TOUCH);
        int gap = Ui.dp(c, 8);
        setPadding(vertical ? 0 : gap / 2, vertical ? gap : 0, vertical ? 0 : gap / 2, vertical ? gap : 0);

        ImageView all = Ui.iconButton(c, palette, R.drawable.home_apps, c.getString(R.string.home_all_apps),
                actions::openDrawer);
        all.setBackground(Ui.touchArea(c, palette.accent, palette.onAccent));
        all.setImageTintList(ColorStateList.valueOf(palette.onAccent));
        addView(all, new LayoutParams(touch, touch));

        LinearLayout row = new LinearLayout(c);
        row.setOrientation(getOrientation());
        row.setGravity(Gravity.CENTER);
        for (AppEntry app : apps) row.addView(favourite(app), new LayoutParams(touch, touch));
        ViewGroup scroll = vertical ? new ScrollView(c) : new HorizontalScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        if (vertical) ((ScrollView) scroll).setFillViewport(true);
        else ((HorizontalScrollView) scroll).setFillViewport(true);
        scroll.addView(row, new ViewGroup.LayoutParams(vertical ? ViewGroup.LayoutParams.MATCH_PARENT
                : ViewGroup.LayoutParams.WRAP_CONTENT, vertical ? ViewGroup.LayoutParams.WRAP_CONTENT
                : ViewGroup.LayoutParams.MATCH_PARENT));
        LayoutParams middle = vertical ? new LayoutParams(touch, 0, 1) : new LayoutParams(0, touch, 1);
        if (vertical) middle.setMargins(0, gap, 0, gap);
        else middle.setMargins(gap, 0, gap, 0);
        addView(scroll, middle);

        addView(Ui.iconButton(c, palette, R.drawable.home_settings, c.getString(R.string.home_settings_title),
                actions::openSettings), new LayoutParams(touch, touch));
    }

    private View favourite(AppEntry app) {
        Context c = getContext();
        ImageView v = new ImageView(c);
        int pad = Ui.dp(c, (Ui.TOUCH - 48) / 2f);
        v.setPadding(pad, pad, pad, pad);
        v.setContentDescription(app.label);
        v.setBackground(Ui.touchArea(c, 0, palette.text));
        v.setFocusable(true);
        v.setOnClickListener(x -> actions.open(app));
        v.setOnLongClickListener(x -> {
            actions.menu(app);
            return true;
        });
        icons.add(v);
        loading.add(AppIcons.into(v, app.component, core, palette));
        return v;
    }
}
