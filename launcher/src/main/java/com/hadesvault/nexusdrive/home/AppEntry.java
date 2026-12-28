/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

/** An app that can be opened. Free of Android types. */
final class AppEntry {
    private static final int MAX_LABEL = 80;

    /** ComponentName.flattenToString(). */
    final String component;
    final String packageName;
    final String label;
    /** Part of the player's own software: it cannot be uninstalled. */
    final boolean system;
    /** The label as the search sees it. */
    final String searchText;

    AppEntry(String component, String packageName, CharSequence label, boolean system) {
        this.component = component;
        this.packageName = packageName;
        this.label = clean(label, packageName);
        this.system = system;
        this.searchText = AppSearch.plain(this.label);
    }

    /** Labels come from other apps: no control characters, no endless names, never empty. */
    private static String clean(CharSequence label, String fallback) {
        if (label == null) return fallback;
        String s = label.length() > 1000 ? label.subSequence(0, 1000).toString() : label.toString();
        s = s.replaceAll("[\\p{Cntrl}\\p{Cf}]+", " ").trim();
        if (s.isEmpty()) return fallback;
        return s.length() > MAX_LABEL ? s.substring(0, MAX_LABEL).trim() : s;
    }
}
