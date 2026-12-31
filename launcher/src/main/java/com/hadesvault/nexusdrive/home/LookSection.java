/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.Theme;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The three themes. */
final class LookSection extends HomeSection {
    LookSection() {
        super("look", R.string.home_theme, R.drawable.home_look, 10);
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        return Collections.singletonList(Row.choice(a.getString(R.string.home_theme), "", CoreKeys.THEME,
                Arrays.asList(Theme.values()), Arrays.asList(a.getString(R.string.home_theme_graphite),
                        a.getString(R.string.home_theme_dusk), a.getString(R.string.home_theme_teal))));
    }
}
