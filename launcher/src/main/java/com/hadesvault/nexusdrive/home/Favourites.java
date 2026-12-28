/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The apps in the dock. Until the user edits the dock it holds a few suggestions from the installed apps. */
final class Favourites {
    static final int MAX = 12;
    private static final String OWN_CAR_DATA = "com.hadesvault.nexusdrive.obd.ObdActivity";

    /** One suggestion for each line, in this order. Whole words of the name or of the package name. */
    private static final String[][] KINDS = {
            {"phone", "dialer", "btphone", "handsfree"},
            {"maps", "navigation", "navi", "waze", "sygic", "organicmaps", "osmand"},
            {"music", "spotify", "btmusic", "audio"},
            {"radio", "fm"},
            {"360", "avm", "aroundview", "panorama"},
    };

    private Favourites() {
    }

    /** The apps to show now, without those that are not installed. */
    static List<AppEntry> current(Settings settings, List<AppEntry> apps) {
        if (!settings.get(HomeKeys.DOCK_EDITED)) return suggest(apps);
        Map<String, AppEntry> installed = new HashMap<>();
        for (AppEntry a : apps) installed.put(a.component, a);
        List<AppEntry> out = new ArrayList<>();
        for (String component : new LinkedHashSet<>(settings.get(HomeKeys.DOCK))) {
            AppEntry a = installed.get(component);
            if (a != null) out.add(a);
        }
        return out;
    }

    static List<String> components(List<AppEntry> apps) {
        List<String> out = new ArrayList<>();
        for (AppEntry a : apps) out.add(a.component);
        return out;
    }

    static void save(Settings settings, List<String> components) {
        settings.set(HomeKeys.DOCK, components);
        settings.set(HomeKeys.DOCK_EDITED, true);
    }

    /** @return false when the dock is full */
    static boolean add(Settings settings, List<AppEntry> apps, String component) {
        List<String> list = components(current(settings, apps));
        if (list.contains(component)) return true;
        if (list.size() >= MAX) return false;
        list.add(component);
        save(settings, list);
        return true;
    }

    static void remove(Settings settings, List<AppEntry> apps, String component) {
        List<String> list = components(current(settings, apps));
        list.remove(component);
        save(settings, list);
    }

    static void move(Settings settings, List<AppEntry> apps, String component, int step) {
        List<String> list = components(current(settings, apps));
        save(settings, moved(list, list.indexOf(component), step));
    }

    /** The list with one item moved by step places; unchanged when that is not possible. */
    static List<String> moved(List<String> list, int from, int step) {
        List<String> out = new ArrayList<>(list);
        int to = from + step;
        if (from < 0 || from >= out.size() || to < 0 || to >= out.size()) return out;
        out.add(to, out.remove(from));
        return out;
    }

    static List<AppEntry> suggest(List<AppEntry> apps) {
        Set<AppEntry> out = new LinkedHashSet<>();
        for (String[] words : KINDS) {
            AppEntry found = byWord(apps, words, true);
            if (found == null) found = byWord(apps, words, false);
            if (found != null) out.add(found);
        }
        for (AppEntry a : apps) {
            if (a.component.endsWith("/" + OWN_CAR_DATA)) out.add(a);
        }
        return new ArrayList<>(out);
    }

    private static AppEntry byWord(List<AppEntry> apps, String[] words, boolean inLabel) {
        for (AppEntry a : apps) {
            String text = inLabel ? a.searchText : a.packageName;
            List<String> parts = Arrays.asList(text.split("[^\\p{L}\\p{N}]+"));
            for (String w : words) {
                if (parts.contains(w)) return a;
            }
        }
        return null;
    }
}
