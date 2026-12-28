/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.util.Arrays;
import java.util.List;

/** Day, night and the accent colour. */
final class LookSection extends HomeSection {
    LookSection() {
        super("look", R.string.home_section_look, R.drawable.home_look, 10);
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        return Arrays.asList(
                Row.choice(a.getString(R.string.home_theme), a.getString(R.string.home_theme_text), CoreKeys.THEME,
                        Arrays.asList(CoreKeys.ThemeMode.AUTO, CoreKeys.ThemeMode.DAY, CoreKeys.ThemeMode.NIGHT),
                        Arrays.asList(a.getString(R.string.home_theme_auto), a.getString(R.string.home_theme_day),
                                a.getString(R.string.home_theme_night))),
                Row.choice(a.getString(R.string.home_accent), "", CoreKeys.ACCENT,
                        Arrays.asList(Palette.Accent.BLUE, Palette.Accent.TEAL, Palette.Accent.GREEN,
                                Palette.Accent.AMBER, Palette.Accent.VIOLET),
                        Arrays.asList(a.getString(R.string.home_accent_blue), a.getString(R.string.home_accent_teal),
                                a.getString(R.string.home_accent_green), a.getString(R.string.home_accent_amber),
                                a.getString(R.string.home_accent_violet))));
    }
}
