/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.widget.ListView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.List;
import java.util.function.Consumer;

/** Lets the user choose one installed app. */
final class AppSheet {
    private AppSheet() {
    }

    /**
     * @param none   label of the button for "no app", or null when an app must be chosen
     * @param chosen gets the component name, or "" for none
     */
    static void open(Activity a, Core core, Palette p, CharSequence title, List<AppEntry> apps, CharSequence none,
                     Consumer<String> chosen) {
        Sheet sheet = new Sheet(a, p, title);
        if (apps.isEmpty()) {
            boolean ready = AppRepo.get(core).state() == AppRepo.State.READY;
            sheet.text(a.getString(ready ? R.string.home_apps_none : R.string.home_apps_loading));
        } else {
            ListView list = new ListView(a);
            list.setDivider(null);
            list.setSelector(Ui.touchArea(a, 0, p.text));
            AppAdapter adapter = new AppAdapter(core, p, false);
            adapter.set(apps);
            list.setAdapter(adapter);
            list.setOnItemClickListener((parent, view, position, id) -> {
                sheet.close();
                chosen.accept(adapter.getItem(position).component);
            });
            sheet.content(list);
        }
        if (none != null) sheet.button(none, false, true, () -> chosen.accept(""));
        sheet.button(a.getString(R.string.home_cancel), false, true, () -> { });
        sheet.show();
    }
}
