/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.util.ArrayList;
import java.util.List;

/** Settings of the card for CarPlay and Android Auto: which app it opens. */
final class PhoneSection implements SettingsSection {
    @Override
    public String id() {
        return InfoModule.PHONE_SECTION;
    }

    @Override
    public int titleRes() {
        return R.string.info_phone_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.info_phone;
    }

    @Override
    public int order() {
        return 210;
    }

    @Override
    public boolean everyday() {
        return false;
    }

    @Override
    public List<Row> rows(RowHost host) {
        Context c = host.activity();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.app(c.getString(R.string.info_phone_app), c.getString(R.string.info_phone_app_note),
                InfoKeys.PHONE_APP, PhoneRules::score));
        if (host.core().settings().get(InfoKeys.PHONE_APP).isEmpty()) {
            CharSequence found = found(c.getPackageManager());
            if (found != null) rows.add(Row.info(c.getString(R.string.info_phone_found), found));
        }
        rows.add(Row.info(c.getString(R.string.info_phone_how), c.getString(R.string.info_phone_how_note)));
        return rows;
    }

    private static CharSequence found(PackageManager pm) {
        ComponentName name = PhoneRules.known(pm);
        if (name == null) return null;
        try {
            return pm.getActivityInfo(name, 0).loadLabel(pm);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }
}
