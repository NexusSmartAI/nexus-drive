/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.util.ArrayList;
import java.util.List;

/** What the app uses and why. The long form is docs/PRIVACY.md. */
final class PrivacySection extends HomeSection {
    private static final int[][] FACTS = {
            {R.string.home_privacy_summary, R.string.home_privacy_summary_text},
            {R.string.home_privacy_position, R.string.home_privacy_position_text},
            {R.string.home_privacy_internet, R.string.home_privacy_internet_text},
            {R.string.home_privacy_car, R.string.home_privacy_car_text},
            {R.string.home_privacy_camera, R.string.home_privacy_camera_text},
            {R.string.home_privacy_radar, R.string.home_privacy_radar_text},
            {R.string.home_privacy_media, R.string.home_privacy_media_text},
            {R.string.home_privacy_diagnostics, R.string.home_privacy_diagnostics_text},
    };

    PrivacySection() {
        super("privacy", R.string.home_section_privacy, R.drawable.home_privacy, 900);
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.action(a.getString(R.string.home_app_permissions), a.getString(R.string.home_app_permissions_text),
                () -> HomeApps.openAppInfo(a, a.getPackageName())));
        for (int[] f : FACTS) rows.add(Row.info(a.getString(f[0]), a.getString(f[1])));
        return rows;
    }
}
