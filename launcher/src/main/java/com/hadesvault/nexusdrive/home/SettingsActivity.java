/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.PageHead;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.SettingsTile;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.TileArt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * The settings: a first page with large tiles, and behind "More" everything else in groups. The rows come from the sections of
 * the packages; this class shows them and carries what they ask for.
 */
public final class SettingsActivity extends NexusActivity {
    private static final String SECTION = "section";
    private static final String GROUP = "group";
    private static final String MORE = "more";
    private static final String WAITING_RESULT = "waiting_result";
    private static final String WAITING_PERMISSION = "waiting_permission";

    private final PermissionAsk permissions = new PermissionAsk();
    private boolean wide;
    /** Behind "More". False: the first page. */
    private boolean more;
    /** The open group, or null for the list alone. */
    private String open;
    /** The first page was skipped, so back leaves the settings. */
    private boolean direct;
    /** The section that the open page shall begin with, once. */
    private String wanted;
    /** Sections that wait for an answer from another screen. They survive process death. */
    private String waitingResult;
    private String waitingPermission;
    private FrameLayout root;
    /** One of the two is in sight. */
    private FirstPage first;
    /** The colours that it was made with. */
    private Palette firstColours;
    private MorePage page;
    private boolean started;
    private Cancel apps = Cancel.NONE;

    /** @param sectionId section to open, or null for the first page */
    public static Intent intent(Context c, String sectionId) {
        return new Intent(c, SettingsActivity.class).putExtra(SECTION, sectionId);
    }

    static void open(Context c, String sectionId) {
        Launch.settings(c, sectionId);
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        wide = getResources().getConfiguration().screenWidthDp >= MorePage.WIDE;
        String section = getIntent().getStringExtra(SECTION);
        SettingsGroups.Group asked = SettingsGroups.holding(groups(), section);
        direct = asked != null;
        if (saved == null) {
            more = direct;
            if (direct) {
                open = asked.id;
                wanted = section;
            }
        } else {
            more = saved.getBoolean(MORE);
            open = saved.getString(GROUP);
            waitingResult = saved.getString(WAITING_RESULT);
            waitingPermission = saved.getString(WAITING_PERMISSION);
        }
        root = new FrameLayout(this);
        setContent(root);
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        AppRepo repo = AppRepo.get(core());
        apps = repo.listen(this::refresh);
        repo.start();
        draw(true);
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
        out.putString(GROUP, open);
        out.putBoolean(MORE, more);
        out.putString(WAITING_RESULT, waitingResult);
        out.putString(WAITING_PERMISSION, waitingPermission);
    }

    @Override
    public void onBackPressed() {
        if (!more || direct && (wide || open != null)) super.onBackPressed();
        else if (!wide && open != null) go(true, null);
        else go(false, null);
    }

    /** Everything stays where it is and only gets other colours. */
    @Override
    protected void onPalette(Palette p) {
        background(p);
        if (started) draw(true);
    }

    private List<SettingsGroups.Group> groups() {
        return SettingsGroups.of(core().registry().sections());
    }

    private void go(boolean more, String group) {
        if (this.more == more && TextUtils.equals(open, group)) return;
        leave();
        this.more = more;
        open = group;
        draw(false);
    }

    /** To the page of one section. */
    private void openSection(String id) {
        SettingsGroups.Group g = SettingsGroups.holding(groups(), id);
        if (g == null) return;
        wanted = id;
        go(true, g.id);
    }

    private void leave() {
        // Which of them were asked for tiles or rows does not matter: leaving twice does nothing.
        for (SettingsSection s : core().registry().sections()) guard(s::onLeave);
    }

    private void withSection(String id, Consumer<SettingsSection> call) {
        SettingsSection s = id == null ? null : core().registry().section(id);
        if (s != null) guard(() -> call.accept(s));
    }

    /** A fault in one section must not close the settings. */
    private void guard(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            fault(e);
        }
    }

    private void fault(RuntimeException e) {
        core().report("settings", e);
        message(getString(R.string.home_section_failed));
    }

    private void draw(boolean keepPlace) {
        if (more) drawMore(keepPlace);
        else drawFirst(keepPlace);
    }

    private PageHead head(CharSequence title) {
        return new PageHead(this, palette(), title, getString(R.string.home_back), this::onBackPressed);
    }

    // ---- The first page

    private void drawFirst(boolean keepPlace) {
        List<SettingsTile> tiles = new ArrayList<>();
        SettingsTile sound = null;
        SettingsTile internet = null;
        for (SettingsSection s : core().registry().sections()) {
            List<SettingsTile> its = Collections.emptyList();
            try {
                its = s.tiles(new Host(s.id()));
            } catch (RuntimeException e) {
                fault(e);
            }
            for (SettingsTile t : its) {
                if (t.id.equals(FirstPage.SOUND)) sound = t;
                else if (t.id.equals(FirstPage.INTERNET)) internet = t;
                else tiles.add(t);
            }
        }
        if (sound != null) tiles.add(sound);
        tiles.add(theme());
        Palette p = palette();
        tiles.add(internet != null ? internet : SettingsTile.key(FirstPage.INTERNET, R.string.home_tile_internet,
                TileArt.internet(this, p), null, () -> openSection("internet"), 1));
        tiles.add(SettingsTile.key("apps", R.string.home_tile_apps, TileArt.myApps(this, p), null,
                () -> WidgetsSection.dock(new Host(WidgetsSection.ID)), 1));
        tiles.add(SettingsTile.key(FirstPage.PLAYER, R.string.home_tile_player, TileArt.playerSettings(this, p), null,
                () -> HomeApps.openAndroidSettings(this), 1));
        int y = 0;
        if (first == null || firstColours != p) {
            if (first != null && keepPlace) y = first.place();
            root.removeAllViews();
            page = null;
            first = new FirstPage(this, core().exec(), p, head(getString(R.string.home_settings_title)), still(),
                    () -> go(true, wide ? groups().get(0).id : null), () -> SetUp.openAgain(this, core()));
            firstColours = p;
            root.addView(first);
        }
        first.show(tiles, SetUp.chain(core()).open(SetUp.missing(this)));
        first.spoken(FirstPage.INTERNET, InternetSection.now(this, core().internet()));
        if (y > 0) first.place(y);
    }

    /** One tap changes everything at once, and nothing has to be saved. */
    private SettingsTile theme() {
        int[] names = {R.string.home_theme_graphite, R.string.home_theme_dusk, R.string.home_theme_teal};
        List<SettingsTile.Answer> answers = new ArrayList<>();
        for (Theme t : Theme.values()) {
            answers.add(new SettingsTile.Answer(getString(names[t.ordinal()]), null, palette().theme == t,
                    () -> core().theme().choose(t)));
        }
        return SettingsTile.choice(FirstPage.THEME, R.string.home_theme, answers, 1);
    }

    // ---- Behind "More"

    private void drawMore(boolean keepPlace) {
        List<SettingsGroups.Group> groups = groups();
        SettingsGroups.Group group = null;
        for (SettingsGroups.Group g : groups) if (g.id.equals(open)) group = g;
        if (group == null && wide) group = groups.get(0);
        open = group == null ? null : group.id;

        MorePage before = page;
        page = new MorePage(this, palette(), head(getString(group == null || wide ? R.string.home_more : group.titleRes)), still());
        if (wide || group == null) page.list(groups, open, id -> go(true, id));
        int tile = -1;
        if (group != null) {
            List<View> tiles = new ArrayList<>();
            for (SettingsSection s : group.sections) {
                if (s.id().equals(wanted)) tile = tiles.size();
                tiles.add(tile(s, group.sections.size() > 1));
            }
            page.page(tiles);
        }
        wanted = null;
        root.removeAllViews();
        first = null;
        root.addView(page);
        if (before != null) page.goOn(before);
        page.place(before != null && keepPlace ? before.place() : 0, tile, before == null ? 0 : before.listPlace());
    }

    private View tile(SettingsSection section, boolean named) {
        List<Row> rows;
        try {
            rows = section.rows(new Host(section.id()));
        } catch (RuntimeException e) {
            fault(e);
            rows = Collections.singletonList(Row.info(getString(R.string.home_section_failed), ""));
        }
        return new RowViews(this, core(), palette(), this::refresh, this::fault)
                .tile(named ? getString(section.titleRes()) : null, rows);
    }

    /** The list stays where it is while the chosen line can be seen. Else it moves by whole lines, which are all equally high. */
    static int see(int y, int top, int bottom, int height) {
        int line = Math.max(1, bottom - top);
        int least = Math.max(0, bottom - height);
        return Math.min(top, y >= least ? y : (least + line - 1) / line * line);
    }

    private void refresh() {
        if (started) draw(true);
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        String id = waitingResult;
        waitingResult = null;
        withSection(id, s -> s.onResult(new Host(id), code, result, data));
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] wanted, int[] results) {
        super.onRequestPermissionsResult(code, wanted, results);
        String id = waitingPermission;
        waitingPermission = null;
        boolean granted = permissions.answered(this, palette(), wanted, results);
        core().position().permissionChanged();
        withSection(id, s -> s.onPermissions(new Host(id), code, granted));
        refresh();
    }

    private void message(CharSequence text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    /** What one section sees of this screen. */
    private final class Host implements RowHost {
        private final String section;

        Host(String section) {
            this.section = section;
        }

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
            waitingResult = section;
            try {
                startActivityForResult(intent, code & 0xFF);
            } catch (ActivityNotFoundException | SecurityException e) {
                waitingResult = null;
                SettingsActivity.this.message(getString(R.string.home_not_available));
            }
        }

        @Override
        public void requestPermissions(int code, String... wanted) {
            waitingPermission = section;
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
