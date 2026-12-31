/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;
import com.hadesvault.nexusdrive.core.SettingsTile;
import com.hadesvault.nexusdrive.core.TileArt;
import com.hadesvault.radar.ui.RadarPages;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The way to the pages of the built-in Radar. Its settings are there, because they live in the process of Radar. */
final class RadarSection implements SettingsSection {
    /** Not null while the tile with the sound is seen. */
    private Cancel listening;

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

    /** Whether Radar makes sounds. Radar itself keeps that; while it has not said it, no answer is chosen. */
    @Override
    public List<SettingsTile> tiles(RowHost host) {
        RadarNews news = host.core().radarNews();
        if (listening == null) {
            listening = news.listen(host::refresh);
            RadarWatch.pageOpen(true);
        }
        Activity a = host.activity();
        Palette p = host.core().theme().palette();
        Boolean on = news.sound();
        return Collections.singletonList(SettingsTile.choice("sound", R.string.info_sound_title, Arrays.asList(
                answer(host, a, p, true, on != null && on), answer(host, a, p, false, on != null && !on)), 1));
    }

    private static SettingsTile.Answer answer(RowHost host, Activity a, Palette p, boolean on, boolean chosen) {
        return new SettingsTile.Answer(a.getString(on ? R.string.info_sound_on : R.string.info_sound_off),
                TileArt.sound(a, p, on, chosen), chosen, () -> {
                    boolean unknown = host.core().radarNews().sound() == null;
                    if (!host.core().radarNews().askSound(on) || unknown) host.message(a.getString(R.string.info_sound_unknown));
                });
    }

    @Override
    public void onLeave() {
        if (listening == null) return;
        listening.cancel();
        listening = null;
        RadarWatch.pageOpen(false);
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
