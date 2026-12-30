/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Intent;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.util.Arrays;
import java.util.List;

/** Leads to the pages "About" and "Diagnostics". */
final class AboutSection extends HomeSection {
    AboutSection() {
        super("about", R.string.home_about_title, R.drawable.home_info, 910);
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        return Arrays.asList(
                Row.action(a.getString(R.string.home_about_app), a.getString(R.string.home_version,
                        host.core().version()), () -> a.startActivity(new Intent(a, AboutActivity.class))),
                Row.action(a.getString(R.string.home_diagnostics_title), a.getString(R.string.home_diagnostics_short),
                        () -> a.startActivity(new Intent(a, DiagnosticsActivity.class))));
    }
}
