/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The downloaded maps in the app's own folder. A map that the app has loaded by itself may be removed when room is
 * needed, the one longest unused first; a map that the user has chosen never is. The time of a file tells its last use.
 */
final class MapShelf {
    /** Two or three large regions. */
    static final long MOST_BYTES = 3072 * TransferRules.MB;
    private static final String HAND = "hand+";
    private static final String AUTO = "auto+";
    private static final String END = ".map";

    static final class Item {
        final File file;
        final String path;
        final boolean byHand;

        Item(File file, String path, boolean byHand) {
            this.file = file;
            this.path = path;
            this.byHand = byHand;
        }
    }

    private MapShelf() {
    }

    /** "asia/japan.map" becomes "auto+asia+japan.map": the names of the server never hold a plus. */
    static String name(String path, boolean byHand) {
        MapCatalog.url(path);
        return (byHand ? HAND : AUTO) + path.replace('/', '+');
    }

    /** @return null for other files */
    static Item item(File file) {
        String n = file.getName();
        boolean hand = n.startsWith(HAND);
        if (!hand && !n.startsWith(AUTO) || !n.endsWith(END)) return null;
        String path = n.substring(HAND.length()).replace('+', '/');
        try {
            MapCatalog.url(path);
        } catch (IllegalArgumentException e) {
            return null;
        }
        return new Item(file, path, hand);
    }

    static List<Item> items(File folder) {
        List<Item> out = new ArrayList<>();
        File[] files = folder.listFiles();
        if (files == null) return out;
        for (File f : files) {
            Item i = item(f);
            if (i != null) out.add(i);
        }
        return out;
    }

    /** The file of a map, or null when it is not there. */
    static File file(File folder, String path) {
        if (path.isEmpty()) return null;
        for (boolean hand : new boolean[]{true, false}) {
            File f = new File(folder, name(path, hand));
            if (f.isFile()) return f;
        }
        return null;
    }

    static void used(File file, long now) {
        // When the clock is wrong or the file system refuses, only the order of removal suffers.
        file.setLastModified(now);
    }

    /** Which maps must go before one of this size comes. Never the one in use and never one that the user has chosen. */
    static List<Item> tooMany(List<Item> items, String inUse, long size, long most) {
        long total = size;
        List<Item> free = new ArrayList<>();
        for (Item i : items) {
            total += i.file.length();
            if (!i.byHand && !i.path.equals(inUse)) free.add(i);
        }
        free.sort(Comparator.comparingLong(i -> i.file.lastModified()));
        List<Item> out = new ArrayList<>();
        for (Item i : free) {
            if (total <= most) break;
            total -= i.file.length();
            out.add(i);
        }
        return out;
    }
}
