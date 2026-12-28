/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Intent;
import android.os.Bundle;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.NexusActivity;

/** Who made the app, its version and the notices. */
public final class AboutActivity extends NexusActivity {
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        PageView page = new PageView(this, palette(), getString(R.string.home_about_title), true);
        page.heading(getString(R.string.core_app_name));
        page.text(getString(R.string.home_version, core().version()));
        page.text(getString(R.string.home_maker));
        page.heading(getString(R.string.home_what));
        page.text(getString(R.string.home_what_text));
        page.heading(getString(R.string.home_notice_safety));
        page.text(getString(R.string.home_notice_safety_text));
        page.heading(getString(R.string.home_notice_map));
        page.text(getString(R.string.home_notice_map_text));
        page.heading(getString(R.string.home_notice_weather));
        page.text(getString(R.string.home_notice_weather_text));
        page.heading(getString(R.string.home_notice_software));
        page.text(getString(R.string.home_notice_software_text));
        page.heading(getString(R.string.home_notice_names));
        page.text(getString(R.string.home_notice_names_text));
        page.button(getString(R.string.home_diagnostics_title), false,
                () -> startActivity(new Intent(this, DiagnosticsActivity.class)));
        setContent(page);
    }
}
