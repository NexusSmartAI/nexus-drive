/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Internet;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.util.Arrays;
import java.util.List;

/** How the phone shares its internet with the player, and whether that works now. Android does the sharing. */
final class InternetSection extends HomeSection {
    private Cancel listening;

    InternetSection() {
        super("internet", R.string.home_section_internet, R.drawable.home_wifi, 90);
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        if (listening == null) listening = host.core().internet().listen(came -> host.refresh());
        Activity a = host.activity();
        return Arrays.asList(
                Row.info(a.getString(R.string.home_internet_now), now(a, host.core().internet())),
                Row.action(a.getString(R.string.home_internet_wifi), a.getString(R.string.home_internet_wifi_text),
                        () -> open(host, Settings.ACTION_WIFI_SETTINGS)),
                Row.action(a.getString(R.string.home_internet_bluetooth),
                        a.getString(R.string.home_internet_bluetooth_text),
                        () -> open(host, Settings.ACTION_BLUETOOTH_SETTINGS)),
                Row.info(a.getString(R.string.home_internet_carplay), a.getString(R.string.home_internet_carplay_text)),
                Row.info(a.getString(R.string.home_internet_use), a.getString(R.string.home_internet_use_text)));
    }

    private static String now(Activity a, Internet internet) {
        Internet.State state = internet.state();
        if (state == Internet.State.NONE) return a.getString(R.string.home_internet_none);
        String way = a.getString(way(internet.way()));
        return a.getString(state == Internet.State.READY ? R.string.home_internet_ready
                : R.string.home_internet_unchecked, way);
    }

    private static int way(Internet.Way way) {
        switch (way) {
            case WIFI:
                return R.string.home_way_wifi;
            case BLUETOOTH:
                return R.string.home_way_bluetooth;
            case MOBILE:
                return R.string.home_way_mobile;
            case CABLE:
                return R.string.home_way_cable;
            default:
                return R.string.home_way_other;
        }
    }

    private static void open(RowHost host, String screen) {
        Activity a = host.activity();
        if (!Launch.start(a, new Intent(screen))) host.message(a.getString(R.string.home_not_available));
    }

    @Override
    public void onLeave() {
        if (listening != null) listening.cancel();
        listening = null;
    }
}
