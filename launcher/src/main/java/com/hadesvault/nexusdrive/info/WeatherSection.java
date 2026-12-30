/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.util.Arrays;
import java.util.List;

/** Settings of the weather. */
final class WeatherSection implements SettingsSection {
    @Override
    public String id() {
        return InfoModule.WEATHER_SECTION;
    }

    @Override
    public int titleRes() {
        return R.string.info_weather_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.info_sky_partly;
    }

    @Override
    public int order() {
        return 300;
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Context c = host.activity();
        return Arrays.asList(
                Row.toggle(c.getString(R.string.info_weather_on), c.getString(R.string.info_weather_on_note),
                        InfoKeys.WEATHER_ON),
                Row.action(c.getString(R.string.info_weather_credit), c.getString(R.string.info_weather_credit_note),
                        () -> open(host, "https://open-meteo.com/")),
                Row.action(c.getString(R.string.info_weather_licence), c.getString(R.string.info_weather_licence_note),
                        () -> open(host, "https://creativecommons.org/licenses/by/4.0/")));
    }

    private static void open(RowHost host, String page) {
        Context c = host.activity();
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(page));
        if (!Launch.start(c, i)) host.message(c.getString(R.string.info_no_browser));
    }
}
