/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.radar.ui.RadarPages;

import java.util.Arrays;
import java.util.List;

/** The way to the pages of the built-in Radar. Its settings are there, because they live in the process of Radar. */
final class RadarSection implements SettingsSection {
    @Override
    public String id() {
        return InfoModule.RADAR_SECTION;
    }

    @Override
    public int titleRes() {
        return R.string.info_radar_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.info_radar;
    }

    @Override
    public int order() {
        return 210;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        return Arrays.asList(
                Row.action(a.getString(R.string.info_radar_set_up), a.getString(R.string.info_radar_set_up_note),
                        () -> open(host, true)),
                Row.action(a.getString(R.string.info_radar_open), a.getString(R.string.info_radar_open_note),
                        () -> open(host, false)),
                Row.info(a.getString(R.string.info_radar_aid), a.getString(R.string.info_radar_aid_note)));
    }

    private static void open(RowHost host, boolean setUp) {
        RadarMemory.ONE.opensPages();
        Launch.start(host.activity(), RadarPages.intent(host.activity(),
                host.core().theme().palette().theme.name(), setUp));
    }
}
