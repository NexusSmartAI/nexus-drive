/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.List;
import java.util.function.Consumer;

/** Draws the rows of one section and saves what the user changes. */
final class RowViews {
    /** Free at the left and right of the words, in dp. */
    private static final int SIDE = 22;
    /** So many answers stand side by side; more are in a list. */
    private static final int IN_SIGHT = 3;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private final Activity activity;
    private final Core core;
    private final Palette palette;
    private final Runnable refresh;
    private final Consumer<RuntimeException> faults;

    RowViews(Activity activity, Core core, Palette palette, Runnable refresh, Consumer<RuntimeException> faults) {
        this.activity = activity;
        this.core = core;
        this.palette = palette;
        this.refresh = refresh;
        this.faults = faults;
    }

    /** All rows of one section on one tile. @param name above them, or null */
    View tile(CharSequence name, List<Row> rows) {
        LinearLayout tile = new LinearLayout(activity);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(Ui.tile(activity, palette));
        int side = Ui.dp(activity, SIDE);
        // A section with one row of the same name needs it only once.
        if (name != null && !(rows.size() == 1 && name.toString().contentEquals(rows.get(0).title))) {
            TextView t = Ui.text(activity, palette.text, 22);
            t.setTypeface(MEDIUM);
            t.setText(name);
            t.setPadding(side, Ui.dp(activity, 16), side, Ui.dp(activity, 4));
            if (Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
            tile.addView(t);
        }
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                View line = new View(activity);
                line.setBackgroundColor(0x17FFFFFF);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        Math.max(1, Ui.dp(activity, 1)));
                lp.setMargins(side, 0, side, 0);
                tile.addView(line, lp);
            }
            tile.addView(view(rows.get(i)));
        }
        return tile;
    }

    private View view(Row row) {
        LinearLayout line = new LinearLayout(activity);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setMinimumHeight(Ui.dp(activity, 72));
        int side = Ui.dp(activity, SIDE);
        int up = Ui.dp(activity, 10);
        line.setPadding(side, up, side, up);

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.text(activity, palette.text, 20);
        title.setText(row.title);
        texts.addView(title);
        boolean answers = row.kind == Row.Kind.CHOICE && row.values.size() <= IN_SIGHT;
        String value = answers ? "" : value(row);
        if (!value.isEmpty()) add(texts, value, palette.accentText);
        if (!TextUtils.isEmpty(row.summary)) add(texts, row.summary, palette.textDim);
        line.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        if (answers) answers(row, line, texts);
        Runnable tap = answers ? null : tap(row, line);
        if (tap != null) {
            line.setBackground(Ui.touchArea(activity, 0, palette.text));
            line.setFocusable(row.enabled);
            if (row.enabled) line.setOnClickListener(v -> guard(tap));
        }
        if (!row.enabled) line.setAlpha(0.45f);
        return line;
    }

    /** All answers in sight, and one tap chooses. Two stand at the end of the line, more need the whole width below it. */
    private void answers(Row row, LinearLayout line, LinearLayout texts) {
        LinearLayout well = new LinearLayout(activity);
        int in = Ui.dp(activity, 4);
        well.setPadding(in, in, in, in);
        well.setBackground(Ui.well(activity, palette, Ui.KEY_RADIUS));
        int now = row.chosen(core.settings());
        for (int i = 0; i < row.values.size(); i++) {
            int index = i;
            TextView t = Ui.text(activity, i == now ? palette.text : palette.textDim, Ui.TEXT_MIN);
            if (i == now) t.setTypeface(MEDIUM);
            t.setText(row.labels.get(i));
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(Ui.dp(activity, Ui.TOUCH));
            t.setPadding(in * 2, in, in * 2, in);
            t.setBackground(Ui.answerArea(activity, palette, i == now));
            t.setSelected(i == now);
            t.setFocusable(row.enabled);
            t.setContentDescription(activity.getString(R.string.home_tile_spoken, row.title, row.labels.get(i)));
            if (row.enabled) {
                t.setOnClickListener(v -> {
                    if (index == now) return;
                    // choose() also calls row.changed.
                    guard(() -> row.choose(core.settings(), index));
                    refresh.run();
                });
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.leftMargin = in;
            well.addView(t, lp);
        }
        if (row.values.size() <= 2 && activity.getResources().getConfiguration().screenWidthDp >= MorePage.WIDE) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.leftMargin = Ui.dp(activity, Ui.GAP);
            line.addView(well, lp);
        } else {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(activity, Ui.GAP);
            texts.addView(well, lp);
        }
    }

    /** At the end of a line that leads on. */
    private void arrow(LinearLayout line) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(activity, 25), Ui.dp(activity, 25));
        lp.leftMargin = Ui.dp(activity, Ui.GAP);
        line.addView(Ui.sign(activity, R.drawable.core_more, palette.faint, 25, null), lp);
    }

    private void add(LinearLayout texts, CharSequence s, int color) {
        TextView t = Ui.text(activity, color, Ui.TEXT_MIN);
        t.setText(s);
        t.setPadding(0, Ui.dp(activity, 2), 0, 0);
        texts.addView(t);
    }

    /** The current value as text, or empty for rows that show it in another way. */
    @SuppressWarnings("unchecked")
    private String value(Row row) {
        switch (row.kind) {
            case CHOICE:
                int at = row.chosen(core.settings());
                return at < 0 ? "" : row.labels.get(at).toString();
            case TEXT:
                String s = core.settings().get((Key<String>) row.key);
                return s.isEmpty() ? activity.getString(R.string.home_value_empty) : s;
            case APP:
                String component = core.settings().get((Key<String>) row.key);
                if (component.isEmpty()) return activity.getString(R.string.home_app_none);
                AppRepo repo = AppRepo.get(core);
                AppEntry app = repo.find(component);
                if (app != null) return app.label;
                return repo.state() == AppRepo.State.READY ? activity.getString(R.string.home_app_missing) : "";
            default:
                return "";
        }
    }

    /** What a tap does, or null. Also adds the switch or arrow at the end of the line. */
    @SuppressWarnings("unchecked")
    private Runnable tap(Row row, LinearLayout line) {
        switch (row.kind) {
            case SWITCH:
                Key<Boolean> key = (Key<Boolean>) row.key;
                Switch s = toggle(core.settings().get(key));
                s.setContentDescription(row.title);
                line.addView(s);
                return () -> {
                    boolean on = !core.settings().get(key);
                    s.setChecked(on);
                    core.settings().set(key, on);
                    changed(row);
                };
            case CHOICE:
                arrow(line);
                return () -> choose(row);
            case TEXT:
                arrow(line);
                return () -> write(row, (Key<String>) row.key);
            case APP:
                arrow(line);
                return () -> chooseApp(row, (Key<String>) row.key);
            case ACTION:
                arrow(line);
                return row.action;
            default:
                return null;
        }
    }

    private Switch toggle(boolean on) {
        Switch s = new Switch(activity);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{palette.accent, palette.textDim}));
        s.setTrackTintList(new ColorStateList(states, new int[]{Palette.alpha(palette.accent, 110), palette.line}));
        s.setChecked(on);
        // The whole line is the target.
        s.setClickable(false);
        s.setFocusable(false);
        s.setMinHeight(Ui.dp(activity, 48));
        s.setPadding(Ui.dp(activity, Ui.GAP), 0, 0, 0);
        return s;
    }

    private void changed(Row row) {
        guard(() -> {
            if (row.changed != null) row.changed.run();
        });
        refresh.run();
    }

    private void guard(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            faults.accept(e);
        }
    }

    private void choose(Row row) {
        Sheet sheet = new Sheet(activity, palette, row.title);
        int now = row.chosen(core.settings());
        for (int i = 0; i < row.values.size(); i++) {
            int index = i;
            sheet.option(row.labels.get(i), i == now, 0, () -> {
                // choose() also calls row.changed.
                guard(() -> row.choose(core.settings(), index));
                refresh.run();
            });
        }
        sheet.show();
    }

    private void write(Row row, Key<String> key) {
        Sheet sheet = new Sheet(activity, palette, row.title);
        EditText field = new EditText(activity);
        field.setText(core.settings().get(key));
        field.setSelection(field.length());
        field.setTextColor(palette.text);
        field.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        field.setBackground(Ui.well(activity, palette, Ui.KEY_RADIUS));
        field.setMinHeight(Ui.dp(activity, Ui.TOUCH));
        int pad = Ui.dp(activity, 16);
        field.setPadding(pad, 0, pad, 0);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setContentDescription(row.title);
        Runnable save = () -> {
            core.settings().set(key, field.getText().toString().trim());
            changed(row);
        };
        field.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            sheet.close();
            save.run();
            return true;
        });
        sheet.body().addView(field);
        sheet.button(activity.getString(R.string.home_cancel), false, true, () -> { });
        sheet.button(activity.getString(R.string.home_save), true, true, save);
        sheet.show();
    }

    private void chooseApp(Row row, Key<String> key) {
        List<AppEntry> apps = AppRepo.get(core).apps();
        try {
            apps = AppSearch.suggested(apps, row.suggest);
        } catch (RuntimeException e) {
            faults.accept(e);
        }
        AppSheet.open(activity, core, palette, row.title, apps, activity.getString(R.string.home_app_none), component -> {
            core.settings().set(key, component);
            changed(row);
        });
    }
}
