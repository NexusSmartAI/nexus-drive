/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * All apps with search. Also holds the ways to Android's settings and the factory home app. Behind them lies the same ground
 * as behind the home screen, at the same place of the screen. That picture exists only while the list is open.
 */
final class DrawerView extends FrameLayout {
    interface Actions {
        void open(AppEntry app);

        void menu(AppEntry app);

        void close();
    }

    private final Core core;
    private final Palette palette;
    private final Actions actions;
    private final AppRepo repo;
    private final EditText search;
    private final AppAdapter adapter;
    private final GridView grid;
    private final FrameLayout note;
    /** Null while closed. */
    private StillView ground;
    private Cancel listening = Cancel.NONE;
    private List<AppEntry> found;

    DrawerView(Activity activity, Core core, Palette p, Actions actions) {
        super(activity);
        this.core = core;
        this.palette = p;
        this.actions = actions;
        this.repo = AppRepo.get(core);
        setBackgroundColor(p.background);
        // Taps between the icons must not reach the home screen.
        setClickable(true);
        setFocusableInTouchMode(true);
        int gap = Ui.dp(activity, Ui.GAP);
        LinearLayout all = new LinearLayout(activity);
        all.setOrientation(LinearLayout.VERTICAL);
        all.setPadding(gap, gap * 2 / 3, gap, 0);
        addView(all);

        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout field = new LinearLayout(activity);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(Ui.well(activity, p, Ui.KEY_RADIUS));
        field.setPadding(gap * 3 / 2, 0, gap, 0);
        ImageView glass = new ImageView(activity);
        glass.setImageResource(R.drawable.home_search);
        glass.setImageTintList(ColorStateList.valueOf(p.textDim));
        field.addView(glass);
        search = searchField(activity);
        field.addView(search, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        top.addView(field, new LinearLayout.LayoutParams(0, Ui.dp(activity, Ui.TOUCH), 1));
        key(top, R.drawable.home_house, R.string.home_factory_home, () -> HomeApps.openFactoryHome(activity, p));
        key(top, R.drawable.home_system, R.string.home_android_settings, () -> HomeApps.openAndroidSettings(activity));
        key(top, R.drawable.home_close, R.string.home_close, actions::close);
        all.addView(top);

        adapter = new AppAdapter(core, p, true);
        grid = new GridView(activity);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(Ui.touchArea(activity, 0, p.text, Ui.KEY_RADIUS));
        grid.setClipToPadding(false);
        grid.setPadding(0, gap, 0, gap);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, v, at, id) -> {
            AppEntry app = adapter.getItem(at);
            if (app != null) actions.open(app);
            else SettingsActivity.open(activity, WidgetsSection.ID);
        });
        grid.setOnItemLongClickListener((parent, v, at, id) -> {
            AppEntry app = adapter.getItem(at);
            if (app != null) actions.menu(app);
            return app != null;
        });
        note = new FrameLayout(activity);
        FrameLayout middle = new FrameLayout(activity);
        middle.addView(grid);
        middle.addView(note);
        all.addView(middle, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }

    private void key(LinearLayout to, int icon, int text, Runnable tap) {
        Context c = getContext();
        ImageView v = Ui.iconButton(c, palette, icon, c.getString(text), tap);
        v.setBackground(Ui.key(c, palette, palette.mapKey0, palette.mapKey1, Ui.KEY_RADIUS));
        int size = Ui.dp(c, Ui.TOUCH);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.leftMargin = Ui.dp(c, Ui.GAP);
        to.addView(v, lp);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        // By the width of the screen, so that the menu beside the list changes nothing.
        int wide = getResources().getConfiguration().screenWidthDp;
        grid.setNumColumns(wide >= 1200 ? 6 : wide >= 1000 ? 5 : wide >= 560 ? 4 : 3);
        // Larger letters of the player get their room.
        float more = Math.max(0, Ui.sp(getContext(), 1) / Ui.dp(getContext(), 100) * 100 - 1) * 25;
        adapter.row(Ui.dp(getContext(), (wide >= 1200 ? 158 : wide >= 1000 ? 140 : 128) + more));
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (ground == null) return;
        // As large as the screen, so that the landscape does not jump. What is outside of the list is cut off.
        View screen = (View) getParent();
        ground.layout(-l, -t, screen.getWidth() - l, screen.getHeight() - t);
    }

    /** Starts to follow the list of apps. @param menu its tile, whose shadow falls on this list too */
    void opened(Still menu) {
        listening.cancel();
        if (ground == null) {
            ground = new StillView(getContext(), core.exec(), palette);
            addView(ground, 0);
            ground.still(menu);
        }
        listening = repo.listen(this::fill);
        repo.start();
        search.setText("");
        fill();
        grid.setSelection(0);
        // Without this the search field takes the focus and the keyboard covers the apps.
        requestFocus();
    }

    void closed() {
        listening.cancel();
        hideKeyboard();
        if (ground != null) removeView(ground);
        ground = null;
    }

    void fill() {
        Set<String> hidden = new HashSet<>(core.settings().get(HomeKeys.HIDDEN));
        found = AppSearch.find(repo.apps(), search.getText().toString(), hidden);
        boolean all = search.length() == 0 && !found.isEmpty();
        adapter.set(found, all && !hidden.isEmpty() ? getContext().getString(R.string.home_drawer_hidden, hidden.size()) : null);
        note.removeAllViews();
        if (!found.isEmpty()) return;
        Context c = getContext();
        View v;
        if (repo.state() == AppRepo.State.FAILED) {
            v = Ui.message(c, palette, c.getString(R.string.home_apps_failed), c.getString(R.string.home_try_again), () -> {
                repo.reload();
                fill();
            });
        } else {
            v = Ui.message(c, palette, c.getString(repo.state() == AppRepo.State.LOADING ? R.string.home_apps_loading
                    : R.string.home_apps_none), null, null);
        }
        note.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private EditText searchField(Context c) {
        EditText e = new EditText(c);
        e.setBackground(null);
        e.setTextColor(palette.text);
        e.setHintTextColor(palette.textDim);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        e.setHint(R.string.home_search_hint);
        e.setSingleLine();
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        e.setPadding(Ui.dp(c, Ui.GAP), 0, 0, 0);
        e.setOnEditorActionListener((v, action, event) -> {
            hideKeyboard();
            if (action == EditorInfo.IME_ACTION_GO && found.size() == 1) actions.open(found.get(0));
            return true;
        });
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                fill();
            }
        });
        return e;
    }

    private void hideKeyboard() {
        InputMethodManager m = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (m != null) m.hideSoftInputFromWindow(getWindowToken(), 0);
    }
}
