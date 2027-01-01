/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.InsetDrawable;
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

/**
 * All apps, the favourites, the key for the phone, and the settings: a rail in landscape, a bar in portrait. Its tile is in the picture behind the
 * screen, see RailStill, and a little smaller than this view, so that the finger has more room than the eye sees.
 */
final class DockView extends LinearLayout {
    interface Actions {
        void openDrawer();

        void openSettings();

        void open(AppEntry app);

        void menu(AppEntry app);
    }

    /** Icons of apps, their distance when there is room for it, and the signs, in dp. */
    private static final int ICON = 54;
    private static final int PITCH = 70;
    private static final int APPS_SIGN = 30;
    private static final int SETTINGS_SIGN = 31;

    private final Core core;
    private final Actions actions;
    private final List<Cancel> loading = new ArrayList<>();
    private final List<ImageView> icons = new ArrayList<>();
    private Palette palette;
    private List<AppEntry> apps = Collections.emptyList();
    /** The app for CarPlay and Android Auto; null for no key. */
    private AppEntry phone;
    /** The apps come from DockMemory. */
    private boolean remembered;
    private boolean built;
    private ImageView all;
    private LinearLayout row;
    /** From the edges of this view to the tile. */
    private final Rect around = new Rect();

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
     * @param phone      the app for CarPlay and Android Auto, or null
     * @param remembered they come from DockMemory, and the real ones will follow
     */
    void apps(List<AppEntry> list, AppEntry phone, boolean remembered) {
        boolean same = this.remembered ? DockMemory.same(list, apps) : list.equals(apps) && iconsShown();
        same &= component(phone).equals(component(this.phone));
        apps = list;
        this.phone = phone;
        this.remembered = remembered;
        // Before the first layout the direction is not known yet; place() builds then.
        if (built && !same) build();
    }

    private static String component(AppEntry a) {
        return a == null ? "" : a.component;
    }

    /** False when an icon could not be read, for example for lack of memory: the next return to home tries it again. */
    private boolean iconsShown() {
        for (ImageView v : icons) {
            if (v.getImageTintList() != null) return false;
        }
        return true;
    }

    /** @param tile and @param dock the drawn menu and this view, as HomePlan has placed them */
    void place(boolean vertical, HomePlan.Box tile, HomePlan.Box dock) {
        int wanted = vertical ? VERTICAL : HORIZONTAL;
        int l = tile.left - dock.left;
        int t = tile.top - dock.top;
        int r = dock.right() - tile.right();
        int b = dock.bottom() - tile.bottom();
        if (built && getOrientation() == wanted && around.left == l && around.top == t && around.right == r && around.bottom == b) return;
        around.set(l, t, r, b);
        setOrientation(wanted);
        build();
    }

    /** While the list of all apps is open its key closes it again. */
    void open(boolean open) {
        if (all != null) all.setSelected(open);
    }

    private void build() {
        built = true;
        for (Cancel c : loading) c.cancel();
        loading.clear();
        icons.clear();
        removeAllViews();
        Context c = getContext();
        boolean vertical = getOrientation() == VERTICAL;
        boolean open = all != null && all.isSelected();
        int touch = Ui.dp(c, Ui.TOUCH);
        int gap = Ui.dp(c, 8);
        // The last cell ends a little before the tile, so that its sign has the same room on all sides.
        int last = Ui.dp(c, RailStill.SIGN) - touch / 2;
        setPadding(vertical ? 0 : around.left, vertical ? around.top : 0, vertical ? 0 : around.right + last,
                vertical ? around.bottom + last : 0);

        all = key(R.drawable.home_apps, c.getString(R.string.home_all_apps), APPS_SIGN, vertical);
        all.setOnClickListener(v -> actions.openDrawer());
        all.setSelected(open);
        addView(all, cell(vertical, touch));

        row = new LinearLayout(c);
        row.setOrientation(getOrientation());
        row.setGravity(Gravity.CENTER);
        for (AppEntry app : apps) row.addView(favourite(app, vertical), cell(vertical, touch));
        if (phone != null) row.addView(phoneKey(phone, vertical), cell(vertical, touch));
        ViewGroup scroll = vertical ? new ScrollView(c) : new HorizontalScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        if (vertical) ((ScrollView) scroll).setFillViewport(true);
        else ((HorizontalScrollView) scroll).setFillViewport(true);
        scroll.addView(row, new ViewGroup.LayoutParams(vertical ? ViewGroup.LayoutParams.MATCH_PARENT
                : ViewGroup.LayoutParams.WRAP_CONTENT, vertical ? ViewGroup.LayoutParams.WRAP_CONTENT
                : ViewGroup.LayoutParams.MATCH_PARENT));
        LayoutParams middle = cell(vertical, 0);
        middle.weight = 1;
        // It ends at the line, and has as much room at the other end: so the icons stand in the middle of the tile.
        if (vertical) middle.setMargins(0, gap, 0, gap / 2);
        else middle.setMargins(gap, 0, gap / 2, 0);
        addView(scroll, middle);

        ImageView settings = key(R.drawable.home_settings, c.getString(R.string.home_settings_title), SETTINGS_SIGN, vertical);
        settings.setOnClickListener(v -> actions.openSettings());
        addView(settings, cell(vertical, touch));
    }

    /** As wide as the whole view: a finger beside the tile still counts. */
    private static LayoutParams cell(boolean vertical, int length) {
        return vertical ? new LayoutParams(LayoutParams.MATCH_PARENT, length) : new LayoutParams(length, LayoutParams.MATCH_PARENT);
    }

    /** The icons stand as in the drawing when there is room, and closer together before one of them has to be scrolled to. */
    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        boolean vertical = getOrientation() == VERTICAL;
        Context c = getContext();
        int touch = Ui.dp(c, Ui.TOUCH);
        int n = row == null ? 0 : row.getChildCount();
        int room = (vertical ? MeasureSpec.getSize(heightSpec) - getPaddingTop() - getPaddingBottom()
                : MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight()) - 2 * touch - Ui.dp(c, 12);
        int length = n == 0 ? touch : Math.max(touch, Math.min(Ui.dp(c, PITCH), room / n));
        for (int i = 0; i < n; i++) {
            ViewGroup.LayoutParams lp = row.getChildAt(i).getLayoutParams();
            if ((vertical ? lp.height : lp.width) == length) continue;
            if (vertical) lp.height = length;
            else lp.width = length;
            row.getChildAt(i).setLayoutParams(lp);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private ImageView key(int sign, CharSequence words, int size, boolean vertical) {
        ImageView v = new ImageView(getContext());
        v.setImageResource(sign);
        v.setImageTintList(ColorStateList.valueOf(palette.text));
        prepare(v, words, size, vertical);
        return v;
    }

    /** @param size of the picture in dp; a very narrow tile makes it smaller */
    private void prepare(ImageView v, CharSequence words, int size, boolean vertical) {
        Context c = getContext();
        int in = Ui.dp(c, 6);
        int pad = Ui.dp(c, 5);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        // Across only the sides of the tile count; the size comes from the length of the cell, which is never less than 64.
        int end = Ui.dp(c, (Ui.TOUCH - size) / 2f);
        if (vertical) v.setPadding(around.left + pad, end, around.right + pad, end);
        else v.setPadding(end, around.top + pad, end, around.bottom + pad);
        v.setContentDescription(words);
        v.setBackground(new InsetDrawable(Ui.touchArea(c, 0, palette.text, Ui.KEY_RADIUS),
                vertical ? around.left + in : in, vertical ? in : around.top + in,
                vertical ? around.right + in : in, vertical ? in : around.bottom + in));
        v.setFocusable(true);
    }

    /** Opens the phone over the whole screen. Its sign is ours, because no app has one that stands for both names. */
    private View phoneKey(AppEntry app, boolean vertical) {
        ImageView v = new RailIcon(getContext());
        prepare(v, getContext().getString(R.string.home_phone_key), ICON, vertical);
        v.setImageBitmap(PhoneKey.picture(palette, Ui.dp(getContext(), ICON)));
        v.setOnClickListener(x -> actions.open(app));
        return v;
    }

    private View favourite(AppEntry app, boolean vertical) {
        ImageView v = new RailIcon(getContext());
        prepare(v, app.label, ICON, vertical);
        v.setOnClickListener(x -> actions.open(app));
        v.setOnLongClickListener(x -> {
            actions.menu(app);
            return true;
        });
        icons.add(v);
        loading.add(AppIcons.into(v, app.component, core, palette, ICON));
        return v;
    }
}
