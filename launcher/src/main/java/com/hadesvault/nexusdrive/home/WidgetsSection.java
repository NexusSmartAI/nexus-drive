/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.ArrayList;
import java.util.List;

/** What stands on the home screen: widgets, the large place, the dock, and hidden apps. */
final class WidgetsSection extends HomeSection {
    static final String ID = "widgets";

    WidgetsSection() {
        super(ID, R.string.home_section_widgets, R.drawable.home_widgets, 20);
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        Settings settings = host.core().settings();
        List<WidgetSpec> widgets = WidgetChoice.ordered(settings, host.core().registry().widgets());
        List<Row> rows = new ArrayList<>();

        List<String> largeIds = new ArrayList<>();
        List<String> largeNames = new ArrayList<>();
        for (WidgetSpec w : widgets) {
            if (!w.canBeLarge) continue;
            largeIds.add(w.id);
            largeNames.add(a.getString(w.titleRes));
        }
        largeIds.add("");
        largeNames.add(a.getString(R.string.home_large_none));
        rows.add(Row.choice(a.getString(R.string.home_large), a.getString(R.string.home_large_text),
                HomeKeys.LARGE, largeIds, largeNames));
        for (WidgetSpec w : widgets) {
            String note = w.id.equals(WidgetSpec.RADAR) ? a.getString(R.string.home_radar_note) : "";
            rows.add(Row.toggle(a.getString(w.titleRes), note, HomeKeys.shown(w.id)));
        }
        rows.add(Row.action(a.getString(R.string.home_order), a.getString(R.string.home_order_text),
                () -> order(host, widgets)));
        rows.add(Row.action(a.getString(R.string.home_dock), a.getString(R.string.home_dock_text), () -> dock(host)));
        int hidden = settings.get(HomeKeys.HIDDEN).size();
        rows.add(Row.action(a.getString(R.string.home_hidden_apps), hidden == 0 ? a.getString(R.string.home_hidden_none)
                : a.getResources().getQuantityString(R.plurals.home_hidden_count, hidden, hidden),
                () -> hidden(host)).enabled(hidden > 0));
        return rows;
    }

    private static void order(RowHost host, List<WidgetSpec> widgets) {
        Activity a = host.activity();
        List<String> ids = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (WidgetSpec w : widgets) {
            ids.add(w.id);
            names.add(a.getString(w.titleRes));
        }
        new OrderSheet(a, palette(host), a.getString(R.string.home_order), ids, names, false, list -> {
            host.core().settings().set(HomeKeys.ORDER, list);
            host.refresh();
        }).sheet().button(a.getString(R.string.home_done), true, true, () -> { }).show();
    }

    private static void dock(RowHost host) {
        Activity a = host.activity();
        AppRepo repo = AppRepo.get(host.core());
        if (repo.state() != AppRepo.State.READY) {
            // Saving now would lose the favourites, because none of them is known yet.
            host.message(a.getString(R.string.home_apps_loading));
            return;
        }
        Settings settings = host.core().settings();
        List<AppEntry> apps = Favourites.current(settings, repo.apps());
        List<String> names = new ArrayList<>();
        for (AppEntry e : apps) names.add(e.label);
        new OrderSheet(a, palette(host), a.getString(R.string.home_dock), Favourites.components(apps), names, true,
                list -> Favourites.save(settings, list)).sheet()
                .button(a.getString(R.string.home_add_app), false, true, () -> addToDock(host))
                .button(a.getString(R.string.home_done), true, true, () -> { })
                .show();
    }

    private static void addToDock(RowHost host) {
        Activity a = host.activity();
        AppRepo repo = AppRepo.get(host.core());
        AppSheet.open(a, host.core(), palette(host), a.getString(R.string.home_add_app), repo.apps(), null, component -> {
            if (!Favourites.add(host.core().settings(), repo.apps(), component)) {
                host.message(a.getString(R.string.home_dock_full));
            }
            dock(host);
        });
    }

    private static void hidden(RowHost host) {
        Activity a = host.activity();
        Settings settings = host.core().settings();
        AppRepo repo = AppRepo.get(host.core());
        Sheet sheet = new Sheet(a, palette(host), a.getString(R.string.home_hidden_apps));
        sheet.text(a.getString(R.string.home_hidden_text));
        for (String component : settings.get(HomeKeys.HIDDEN)) {
            AppEntry app = repo.find(component);
            String name = app != null ? app.label : component.substring(0, Math.max(0, component.indexOf('/')));
            sheet.action(R.drawable.home_show, name, () -> {
                List<String> rest = new ArrayList<>(settings.get(HomeKeys.HIDDEN));
                rest.remove(component);
                settings.set(HomeKeys.HIDDEN, rest);
                host.refresh();
            });
        }
        sheet.button(a.getString(R.string.home_close), false, true, () -> { }).show();
    }

    private static Palette palette(RowHost host) {
        return host.core().theme().palette();
    }
}
