/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** All settings. Wide screens show the list of sections and one section side by side. */
public final class SettingsActivity extends NexusActivity {
    private static final String SECTION = "section";
    private static final String MORE = "more";
    private static final String WAITING_RESULT = "waiting_result";
    private static final String WAITING_PERMISSION = "waiting_permission";
    private static final int WIDE_DP = 720;

    private final RowHost host = new Host();
    private final PermissionAsk permissions = new PermissionAsk();
    private boolean wide;
    /** All sections stand in the list, not only the ones for every day. */
    private boolean more;
    /** The section on the screen, or null for the list alone. */
    private String open;
    /** The list was skipped, so back leaves the settings. */
    private boolean direct;
    /** Sections that wait for an answer from another screen. They survive process death. */
    private String waitingResult;
    private String waitingPermission;
    private LinearLayout root;
    private ScrollView page;
    /** The list of sections and the chosen line in it; null when they are not on the screen. */
    private ScrollView list;
    private View chosenLine;
    private boolean started;
    private Cancel apps = Cancel.NONE;

    /** @param sectionId section to open, or null for the list */
    public static Intent intent(Context c, String sectionId) {
        return new Intent(c, SettingsActivity.class).putExtra(SECTION, sectionId);
    }

    static void open(Context c, String sectionId) {
        Launch.settings(c, sectionId);
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String wanted = getIntent().getStringExtra(SECTION);
        direct = known(wanted);
        open = saved == null ? wanted : saved.getString(SECTION);
        if (saved != null) {
            waitingResult = saved.getString(WAITING_RESULT);
            waitingPermission = saved.getString(WAITING_PERMISSION);
        }
        if (!known(open)) open = null;
        more = saved != null && saved.getBoolean(MORE)
                || open != null && !core().registry().section(open).everyday();
        wide = getResources().getConfiguration().screenWidthDp >= WIDE_DP;
        if (wide && open == null) {
            List<SettingsSection> all = core().registry().sections();
            // The first one is for every day.
            if (!all.isEmpty()) open = all.get(0).id();
        }
        root = new LinearLayout(this);
        setContent(root);
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        AppRepo repo = AppRepo.get(core());
        apps = repo.listen(this::refresh);
        repo.start();
        draw(false);
    }

    @Override
    protected void onStop() {
        started = false;
        apps.cancel();
        leave();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Sheet.closeAll(this);
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(SECTION, open);
        out.putBoolean(MORE, more);
        out.putString(WAITING_RESULT, waitingResult);
        out.putString(WAITING_PERMISSION, waitingPermission);
    }

    @Override
    public void onBackPressed() {
        if (!wide && open != null && !direct) go(null);
        else super.onBackPressed();
    }

    private boolean known(String id) {
        return id != null && core().registry().section(id) != null;
    }

    private void go(String id) {
        if (TextUtils.equals(open, id)) return;
        leave();
        open = id;
        draw(false);
    }

    private void leave() {
        withSection(open, SettingsSection::onLeave);
    }

    /** A fault in one section must not close the settings. */
    private void withSection(String id, Consumer<SettingsSection> call) {
        SettingsSection s = id == null ? null : core().registry().section(id);
        if (s == null) return;
        try {
            call.accept(s);
        } catch (RuntimeException e) {
            fault(e);
        }
    }

    private void fault(RuntimeException e) {
        core().report("settings", e);
        message(getString(R.string.home_section_failed));
    }

    private void draw(boolean keepPlace) {
        int y = keepPlace && page != null ? page.getScrollY() : 0;
        int listY = list == null ? 0 : list.getScrollY();
        root.removeAllViews();
        page = null;
        list = null;
        chosenLine = null;
        if (wide) {
            root.addView(sectionList(), new LinearLayout.LayoutParams(Ui.dp(this, 280),
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (open != null) root.addView(sectionPage(core().registry().section(open)), rest);
        else if (!wide) root.addView(sectionList(), rest);
        if (page != null && y > 0) {
            ScrollView p = page;
            p.post(() -> p.scrollTo(0, y));
        }
        if (list != null) {
            ScrollView l = list;
            View line = chosenLine;
            l.post(() -> l.scrollTo(0, line == null ? listY : see(listY, line.getTop(), line.getBottom(), l.getHeight())));
        }
    }

    /** The list stays where it is while the chosen line can be seen. Else it moves by whole lines, which are all equally high. */
    static int see(int y, int top, int bottom, int height) {
        int line = Math.max(1, bottom - top);
        int least = Math.max(0, bottom - height);
        return Math.min(top, y >= least ? y : (least + line - 1) / line * line);
    }

    private View sectionList() {
        LinearLayout list = column();
        for (boolean everyday : new boolean[]{true, false}) {
            if (!everyday) {
                list.addView(line(getString(more ? R.string.home_less : R.string.home_more),
                        more ? R.drawable.home_up : R.drawable.home_down, false, this::more));
                if (!more) break;
            }
            for (SettingsSection s : core().registry().sections()) {
                if (s.everyday() != everyday) continue;
                boolean chosen = wide && s.id().equals(open);
                View row = line(getString(s.titleRes()), s.iconRes(), chosen, () -> go(s.id()));
                if (chosen) chosenLine = row;
                list.addView(row);
            }
        }
        return screen(getString(R.string.home_settings_title), this::finish, list, false);
    }

    /** The open page stays where it is, also when its line is not in the list any more. */
    private void more() {
        more = !more;
        refresh();
    }

    private View line(CharSequence title, int iconRes, boolean chosen, Runnable tap) {
        Palette p = palette();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, Ui.TOUCH));
        int pad = Ui.dp(this, 16);
        row.setPadding(pad, 0, pad, 0);
        row.setBackground(Ui.touchArea(this, chosen ? p.raised : 0, p.text));
        row.setSelected(chosen);
        row.setFocusable(true);
        row.setOnClickListener(v -> tap.run());
        ImageView icon = new ImageView(this);
        if (iconRes != 0) icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(chosen ? p.accentText : p.textDim));
        int size = Ui.dp(this, 28);
        row.addView(icon, new LinearLayout.LayoutParams(size, size));
        TextView t = Ui.text(this, p.text, 20);
        t.setText(title);
        t.setMaxLines(2);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(pad, 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private View sectionPage(SettingsSection section) {
        LinearLayout list = column();
        List<Row> rows;
        try {
            rows = section.rows(host);
        } catch (RuntimeException e) {
            fault(e);
            rows = Collections.singletonList(Row.info(getString(R.string.home_section_failed), ""));
        }
        RowViews views = new RowViews(this, core(), palette(), this::refresh, this::fault);
        for (Row r : rows) list.addView(views.view(r));
        return screen(getString(section.titleRes()), wide ? null : this::onBackPressed, list, true);
    }

    /** A heading with an optional back arrow above a scrolling column. */
    private View screen(CharSequence title, Runnable back, View content, boolean isPage) {
        int gap = Ui.dp(this, Ui.GAP);
        LinearLayout out = column();
        out.setPadding(gap, 0, gap, 0);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinimumHeight(Ui.dp(this, Ui.TOUCH));
        if (back != null) {
            head.addView(Ui.iconButton(this, palette(), R.drawable.home_back, getString(R.string.home_back), back));
        }
        TextView t = Ui.text(this, palette().text, 26);
        t.setText(title);
        t.setPadding(back == null ? gap : gap / 2, 0, 0, 0);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        head.addView(t);
        out.addView(head);
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, gap);
        scroll.addView(content);
        out.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        if (isPage) page = scroll;
        else list = scroll;
        return out;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void refresh() {
        if (started) draw(true);
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        String id = waitingResult;
        waitingResult = null;
        withSection(id, s -> s.onResult(host, code, result, data));
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        String id = waitingPermission;
        waitingPermission = null;
        boolean granted = permissions.answered(this, palette(), wanted, results);
        core().position().permissionChanged();
        withSection(id, s -> s.onPermissions(host, code, granted));
        refresh();
    }

    private void message(CharSequence text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    /** What the sections see of this screen. */
    private final class Host implements RowHost {
        @Override
        public Activity activity() {
            return SettingsActivity.this;
        }

        @Override
        public Core core() {
            return SettingsActivity.this.core();
        }

        @Override
        public void refresh() {
            SettingsActivity.this.refresh();
        }

        @Override
        public void startForResult(Intent intent, int code) {
            waitingResult = open;
            try {
                startActivityForResult(intent, code & 0xFF);
            } catch (ActivityNotFoundException | SecurityException e) {
                waitingResult = null;
                SettingsActivity.this.message(getString(R.string.home_not_available));
            }
        }

        @Override
        public void requestPermissions(int code, String... wanted) {
            waitingPermission = open;
            permissions.ask(SettingsActivity.this, code & 0xFF, wanted);
        }

        @Override
        public void message(CharSequence text) {
            SettingsActivity.this.message(text);
        }

        @Override
        public void confirm(CharSequence title, CharSequence text, CharSequence yesLabel, Runnable yes) {
            new Sheet(SettingsActivity.this, palette(), title).text(text)
                    .button(getString(R.string.home_cancel), false, true, () -> { })
                    .button(yesLabel, true, true, yes)
                    .show();
        }
    }
}
