/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

/** Which map was being loaded when the engine or the internet went off. Kept as a small file beside the half map. */
final class PendingMap {
    final String path;
    final long size;
    /** The user has chosen this map; otherwise the app has. */
    final boolean byHand;

    PendingMap(String path, long size, boolean byHand) {
        this.path = path;
        this.size = size;
        this.byHand = byHand;
    }

    /** Tells this file from a newer one of the same map. */
    String mark() {
        return path + " " + size;
    }

    String text() {
        return path + "\n" + size + "\n" + (byHand ? "hand" : "auto") + "\n";
    }

    /** @return null when the text is damaged, for example cut off with the power */
    static PendingMap parse(String text) {
        String[] l = text.split("\n", -1);
        if (l.length != 4 || !l[2].equals("hand") && !l[2].equals("auto")) return null;
        try {
            MapCatalog.url(l[0]);
            long size = Long.parseLong(l[1]);
            if (size <= 0 || MapCatalog.isFolder(l[0]) || l[0].isEmpty()) return null;
            return new PendingMap(l[0], size, l[2].equals("hand"));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
