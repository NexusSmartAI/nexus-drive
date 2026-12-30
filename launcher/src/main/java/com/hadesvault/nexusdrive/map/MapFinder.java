/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Https;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds the map of a country on the map server. The server learns which country it is, never the position: of a country
 * that is offered in parts, the first bytes of every part are read, and the right one is chosen here.
 */
final class MapFinder {
    /** The questions, as an interface so that tests need no internet. Both block. */
    interface Server {
        /** The entries of a folder page. */
        List<String> folder(String path) throws IOException;

        Https.Beginning beginning(String path) throws IOException;

        /** Between two questions. */
        void rest() throws IOException;
    }

    static final Server REAL = new Server() {
        @Override
        public List<String> folder(String path) throws IOException {
            return MapCatalog.parse(new String(Https.get(MapCatalog.url(path), MapCatalog.MAX_PAGE_BYTES),
                    StandardCharsets.UTF_8));
        }

        @Override
        public Https.Beginning beginning(String path) throws IOException {
            return Https.beginning(MapCatalog.url(path), MapBox.BYTES);
        }

        @Override
        public void rest() throws IOException {
            try {
                Thread.sleep(150);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("stopped");
            }
        }
    };

    /** More parts than any country has. */
    private static final int MOST_PARTS = 120;

    private final Server server;
    private final long mostBytes;
    private boolean large;

    MapFinder(Server server, long mostBytes) {
        this.server = server;
        this.mostBytes = mostBytes;
    }

    /** @throws MapFormatException "not_offered", or "too_large" when there is one that the user must decide about */
    PendingMap find(Country country, double lat, double lon) throws IOException {
        large = false;
        List<String> page;
        try {
            page = server.folder(country.folder);
        } catch (Https.Refused e) {
            if (e.code != 404) throw e;
            throw new MapFormatException("not_offered");
        }
        List<String> entries = country.pick(page);
        List<String> paths = new ArrayList<>();
        for (String entry : entries) paths.add(country.folder + entry);
        PendingMap found = null;
        if (country.onlyParts()) {
            found = part(paths, lat, lon);
        } else {
            for (int i = 0; i < paths.size() && found == null; i++) {
                String path = paths.get(i);
                found = part(MapCatalog.isFolder(path) ? files(path) : Collections.singletonList(path), lat, lon);
            }
        }
        if (found == null) throw new MapFormatException(large ? "too_large" : "not_offered");
        return found;
    }

    /** The files of a folder, and those of the folders in it that have no file of the same name beside them. */
    private List<String> files(String folder) throws IOException {
        List<String> out = new ArrayList<>();
        List<String> page = server.folder(folder);
        for (String e : page) if (!MapCatalog.isFolder(e)) out.add(folder + e);
        for (String e : page) {
            if (!MapCatalog.isFolder(e) || page.contains(e.substring(0, e.length() - 1) + ".map")) continue;
            server.rest();
            for (String inner : server.folder(folder + e)) {
                if (!MapCatalog.isFolder(inner)) out.add(folder + e + inner);
            }
        }
        return out;
    }

    /** Of the files whose area holds the place, the one in whose middle it lies most. */
    private PendingMap part(List<String> paths, double lat, double lon) throws IOException {
        PendingMap best = null;
        double least = Double.MAX_VALUE;
        int count = 0;
        for (String path : paths) {
            if (++count > MOST_PARTS) break;
            if (count > 1) server.rest();
            Https.Beginning b = server.beginning(path);
            MapBox box = MapBox.read(b.body);
            if (box == null || b.size <= 0 || !box.holds(lat, lon)) continue;
            if (b.size > mostBytes) {
                large = true;
                continue;
            }
            double edge = box.edge(lat, lon);
            if (edge >= least) continue;
            least = edge;
            best = new PendingMap(path, b.size, false);
        }
        return best;
    }
}
