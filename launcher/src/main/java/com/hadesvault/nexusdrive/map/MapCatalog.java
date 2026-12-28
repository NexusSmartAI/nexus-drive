/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The folders and map files that the map server offers, read from its plain folder pages. Free of Android.
 * A page is untrusted: only links with a simple name inside the same folder count, everything else is left out.
 */
final class MapCatalog {
    static final String ROOT = "https://download.mapsforge.org/maps/v5/";
    static final int MAX_PAGE_BYTES = 512 * 1024;
    static final int MAX_ENTRIES = 400;
    private static final int MAX_PATH = 200;
    private static final String NAME = "[A-Za-z0-9][A-Za-z0-9_-]{0,60}";
    private static final Pattern LINK = Pattern.compile("href\\s*=\\s*[\"'](?:\\./)?(" + NAME + "(?:/|\\.map))[\"']",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FOLDER = Pattern.compile("(?:" + NAME + "/){0,4}");
    private static final Pattern FILE = Pattern.compile("(?:" + NAME + "/){0,4}" + NAME + "\\.map");

    private MapCatalog() {
    }

    /** Names of the folders (they end with a slash) and then of the map files on a page, without doubles. */
    static List<String> parse(String page) {
        Set<String> folders = new LinkedHashSet<>();
        Set<String> files = new LinkedHashSet<>();
        Matcher m = LINK.matcher(page);
        while (folders.size() + files.size() < MAX_ENTRIES && m.find()) {
            String name = m.group(1);
            (isFolder(name) ? folders : files).add(name);
        }
        List<String> out = new ArrayList<>(folders);
        out.addAll(files);
        return out;
    }

    static boolean isFolder(String name) {
        return name.endsWith("/");
    }

    /** The address of a folder ("", "asia/") or file ("asia/japan.map"). */
    static String url(String path) {
        boolean good = path.length() <= MAX_PATH && (FOLDER.matcher(path).matches() || FILE.matcher(path).matches());
        if (!good) throw new IllegalArgumentException("map path");
        return ROOT + path;
    }

    /** The folder above; the top folder stays itself. */
    static String parent(String folder) {
        int cut = folder.lastIndexOf('/', folder.length() - 2);
        return cut < 0 ? "" : folder.substring(0, cut + 1);
    }

    /** A readable name for the last part: "asia/new-zealand.map" becomes "New Zealand". */
    static String title(String path) {
        String name = isFolder(path) ? path.substring(0, path.length() - 1) : path;
        name = name.substring(name.lastIndexOf('/') + 1);
        if (name.endsWith(".map")) name = name.substring(0, name.length() - 4);
        StringBuilder out = new StringBuilder();
        for (String word : name.split("[-_]+")) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.toString();
    }
}
