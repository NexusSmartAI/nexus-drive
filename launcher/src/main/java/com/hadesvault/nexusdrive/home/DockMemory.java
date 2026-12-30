/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * The dock as it was seen last. After a start home shows it at once, until the installed apps have been read. The entries are
 * only for looking at and opening; the dock itself must never be saved from them. Free of Android.
 */
final class DockMemory {
    /** Not allowed in names of packages and classes. Everything after the second one is the name of the app. */
    private static final char BETWEEN = '|';

    private DockMemory() {
    }

    static void keep(Settings settings, List<AppEntry> dock) {
        List<String> out = new ArrayList<>();
        for (AppEntry a : dock) {
            out.add((a.system ? "1" : "0") + BETWEEN + a.component + BETWEEN + a.label);
        }
        settings.set(HomeKeys.DOCK_SEEN, out);
    }

    static List<AppEntry> read(Settings settings) {
        List<AppEntry> out = new ArrayList<>();
        for (String s : settings.get(HomeKeys.DOCK_SEEN)) {
            int first = s.indexOf(BETWEEN);
            int second = s.indexOf(BETWEEN, first + 1);
            if (first != 1 || second < 0) continue;
            String component = s.substring(2, second);
            int slash = component.indexOf('/');
            if (slash <= 0 || slash == component.length() - 1) continue;
            out.add(new AppEntry(component, component.substring(0, slash), s.substring(second + 1), s.charAt(0) == '1'));
        }
        return out;
    }

    /** Whether both would look the same and open the same apps. */
    static boolean same(List<AppEntry> a, List<AppEntry> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            AppEntry x = a.get(i);
            AppEntry y = b.get(i);
            if (!x.component.equals(y.component) || !x.label.equals(y.label) || x.system != y.system) return false;
        }
        return true;
    }
}
