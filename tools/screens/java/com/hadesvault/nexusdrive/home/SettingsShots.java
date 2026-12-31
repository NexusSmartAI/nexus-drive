/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.SettingsTile;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.TileArt;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import screens.Res;
import screens.Shots;
import screens.Stage;

/** The settings, their dialogs, and the pages about the app. */
final class SettingsShots {
    /** The tiles that another edition of the app adds: they are on the samples. */
    private static final class Extra implements SettingsSection {
        private final int title = Res.extra("Recording");
        private final int copy = Res.extra("Copy to USB");

        @Override
        public String id() {
            return "extra";
        }

        @Override
        public int titleRes() {
            return title;
        }

        @Override
        public int iconRes() {
            return R.drawable.core_record;
        }

        @Override
        public int order() {
            return 800;
        }

        @Override
        public List<Row> rows(RowHost host) {
            return Collections.singletonList(Row.info("Recording", "On"));
        }

        @Override
        public List<SettingsTile> tiles(RowHost host) {
            Palette p = host.core().theme().palette();
            return Arrays.asList(
                    SettingsTile.key("copy", copy, TileArt.copyToUsb(host.activity(), p), "12 GB, not copied yet", () -> { }, 2),
                    // The samples have internet, and this PC has no network that Android would know.
                    SettingsTile.key(FirstPage.INTERNET, R.string.home_tile_internet, TileArt.internet(host.activity(), p), null, () -> { }, 1),
                    SettingsTile.choice("recording", title, Arrays.asList(
                            new SettingsTile.Answer("On", TileArt.record(host.activity(), p, true), true, () -> { }),
                            new SettingsTile.Answer("Pause", TileArt.pause(host.activity(), p, false), false, () -> { })), 1));
        }
    }

    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            String n = Players.number(t);
            s.add(n + "-settings", () -> first(t, true));
            s.add(n + "-settings-public", () -> first(t, false));
            for (String id : new String[]{"general", "radar", "map", "camera", "obd", "widgets", "privacy", "about"}) {
                s.add(n + "-more-" + id, () -> section(t, id));
            }
            s.add(n + "-sheet", () -> tap(t, "map", "Navigation app"));
            s.add(n + "-about", () -> {
                player(t, false);
                return Stage.picture(Stage.start(AboutActivity.class, null));
            });
            s.add(n + "-diagnostics", () -> {
                player(t, false);
                return Stage.picture(Stage.start(DiagnosticsActivity.class, null));
            });
        }
        int[][] sizes = {{1024, 600}, {800, 480}, {600, 1024}};
        for (int[] z : sizes) {
            String n = String.valueOf(z[0]);
            s.add("settings-" + n, z[0], z[1], 1, () -> first(Theme.DUSK, true));
            s.add("settings-public-" + n, z[0], z[1], 1, () -> first(Theme.DUSK, false));
            s.add("more-" + n, z[0], z[1], 1, () -> section(Theme.DUSK, "general"));
            s.add("sheet-" + n, z[0], z[1], 1, () -> tap(Theme.DUSK, "map", "Navigation app"));
        }
        s.add("settings-large-letters", 800, 480, 1.5f, () -> first(Theme.TEAL, false));
        s.add("settings-setup", () -> {
            Core core = player(Theme.GRAPHITE, false);
            core.settings().reset(HomeKeys.SET_UP_AGREED);
            core.radarNews().soundIs(null);
            return Stage.picture(Stage.start(SettingsActivity.class, null));
        });
        // One tap, and the page is still the same page.
        s.add("settings-after-tap", () -> {
            player(Theme.GRAPHITE, false);
            SettingsActivity a = Stage.start(SettingsActivity.class, null);
            Stage.picture(a);
            described(a.getWindow().getDecorView(), "Theme. Teal").performClick();
            return Stage.picture(a);
        });
        s.add("settings-pressed", () -> {
            player(Theme.DUSK, false);
            SettingsActivity a = Stage.start(SettingsActivity.class, null);
            Stage.picture(a);
            for (String name : new String[]{"My apps", "Theme. Teal", "Radar sound. Off"}) {
                described(a.getWindow().getDecorView(), name).setPressed(true);
            }
            return Stage.picture(a);
        });
    }

    private static Core player(Theme t, boolean extra) {
        Core core = Players.with(t);
        core.settings().set(HomeKeys.SET_UP_AGREED, SetUpChain.NOTICE);
        core.radarNews().soundIs(true);
        if (extra) core.registry().settings(new Extra());
        return core;
    }

    private static BufferedImage first(Theme t, boolean extra) throws Exception {
        player(t, extra);
        return Stage.picture(Stage.start(SettingsActivity.class, null));
    }

    private static BufferedImage section(Theme t, String id) throws Exception {
        player(t, false);
        return Stage.picture(Stage.start(SettingsActivity.class, SettingsActivity.intent(Stage.app(), id)));
    }

    private static BufferedImage tap(Theme t, String id, String line) throws Exception {
        player(t, false);
        SettingsActivity a = Stage.start(SettingsActivity.class, SettingsActivity.intent(Stage.app(), id));
        Stage.picture(a);
        View v = Stage.text(a.getWindow().getDecorView(), line);
        while (!v.hasOnClickListeners()) v = (View) v.getParent();
        v.performClick();
        return Stage.picture(a);
    }

    private static View described(View in, String text) {
        if (in.getContentDescription() != null && text.contentEquals(in.getContentDescription())) return in;
        if (!(in instanceof ViewGroup)) return null;
        for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
            View v = described(((ViewGroup) in).getChildAt(i), text);
            if (v != null) return v;
        }
        return null;
    }
}
