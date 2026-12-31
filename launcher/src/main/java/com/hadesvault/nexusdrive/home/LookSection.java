/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The colours: dark, light or with the headlamps. */
final class LookSection extends HomeSection {
    LookSection() {
        super("look", R.string.home_section_look, R.drawable.home_look, 10);
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        return Collections.singletonList(
                Row.choice(a.getString(R.string.home_theme), a.getString(explain(host.core())), CoreKeys.THEME,
                        Arrays.asList(CoreKeys.ThemeMode.NIGHT, CoreKeys.ThemeMode.DAY, CoreKeys.ThemeMode.LAMPS),
                        Arrays.asList(a.getString(R.string.home_theme_dark), a.getString(R.string.home_theme_light),
                                a.getString(R.string.home_theme_lamps))).onChanged(host::refresh));
    }

    private static int explain(Core core) {
        if (core.settings().get(CoreKeys.THEME) != CoreKeys.ThemeMode.LAMPS) return R.string.home_theme_text;
        return core.theme().lampsKnown() ? R.string.home_theme_lamps_text : R.string.home_theme_lamps_unknown;
    }
}
