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
import com.hadesvault.nexusdrive.core.Ui;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** All apps with search. Also holds the ways to Android's settings and the factory home app. */
final class DrawerView extends LinearLayout {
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
    private Cancel listening = Cancel.NONE;
    private List<AppEntry> found;

    DrawerView(Activity activity, Core core, Palette p, Actions actions) {
        super(activity);
        this.core = core;
        this.palette = p;
        this.actions = actions;
        this.repo = AppRepo.get(core);
        setOrientation(VERTICAL);
        setBackgroundColor(p.background);
        // Taps between the icons must not reach the home screen.
        setClickable(true);
        setFocusableInTouchMode(true);
        int gap = Ui.dp(activity, Ui.GAP);
        setPadding(gap, gap / 2, gap, 0);

        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout field = new LinearLayout(activity);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setBackground(Ui.area(activity, p.raised));
        field.setPadding(gap, 0, gap, 0);
        ImageView glass = new ImageView(activity);
        glass.setImageResource(R.drawable.home_search);
        glass.setImageTintList(ColorStateList.valueOf(p.textDim));
        field.addView(glass);
        search = searchField(activity);
        field.addView(search, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1));
        LayoutParams wide = new LayoutParams(0, Ui.dp(activity, Ui.TOUCH), 1);
        wide.rightMargin = gap / 2;
        top.addView(field, wide);
        top.addView(Ui.iconButton(activity, p, R.drawable.home_house,
                activity.getString(R.string.home_factory_home), () -> HomeApps.openFactoryHome(activity, p)));
        top.addView(Ui.iconButton(activity, p, R.drawable.home_system,
                activity.getString(R.string.home_android_settings), () -> HomeApps.openAndroidSettings(activity)));
        top.addView(Ui.iconButton(activity, p, R.drawable.home_close, activity.getString(R.string.home_close),
                actions::close));
        addView(top);

        adapter = new AppAdapter(core, p, true);
        grid = new GridView(activity);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(activity, 124));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(Ui.touchArea(activity, 0, p.text));
        grid.setClipToPadding(false);
        grid.setPadding(0, gap / 2, 0, gap);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, v, at, id) -> actions.open(adapter.getItem(at)));
        grid.setOnItemLongClickListener((parent, v, at, id) -> {
            actions.menu(adapter.getItem(at));
            return true;
        });
        note = new FrameLayout(activity);
        FrameLayout middle = new FrameLayout(activity);
        middle.addView(grid);
        middle.addView(note);
        addView(middle, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
    }

    /** Starts to follow the list of apps. */
    void opened() {
        listening.cancel();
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
    }

    void fill() {
        Set<String> hidden = new HashSet<>(core.settings().get(HomeKeys.HIDDEN));
        found = AppSearch.find(repo.apps(), search.getText().toString(), hidden);
        adapter.set(found);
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
