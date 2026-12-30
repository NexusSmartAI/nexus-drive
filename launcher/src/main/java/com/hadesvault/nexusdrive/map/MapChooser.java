/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.content.Context;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Https;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The part of the map settings where the user looks for a region on the map server. Main thread only. */
final class MapChooser {
    private final Runnable changed;
    private final AutoMap auto;
    private Cancel job = Cancel.NONE;
    private boolean open;
    private boolean loading;
    private String folder = "";
    private List<String> names = Collections.emptyList();
    /** The file whose size is being asked for, or null. */
    private String asking;

    MapChooser(AutoMap auto, Runnable changed) {
        this.auto = auto;
        this.changed = changed;
    }

    boolean isOpen() {
        return open;
    }

    void close() {
        job.cancel();
        job = Cancel.NONE;
        open = false;
        loading = false;
        asking = null;
        folder = "";
        names = Collections.emptyList();
    }

    /** Shows a folder of the server; "" is the top. */
    void load(RowHost host, String wanted) {
        Context c = host.activity();
        job.cancel();
        open = true;
        loading = true;
        asking = null;
        job = host.core().exec().fetch(() -> MapCatalog.parse(new String(
                Https.get(MapCatalog.url(wanted), MapCatalog.MAX_PAGE_BYTES), StandardCharsets.UTF_8)), found -> {
            if (found.isEmpty()) {
                failed(host, c.getString(R.string.map_list_empty));
                return;
            }
            loading = false;
            folder = wanted;
            names = found;
            changed.run();
        }, e -> failed(host, c.getString(R.string.map_no_connection)));
        changed.run();
    }

    /** Goes back to the last list, or out of the chooser when there is none. */
    private void failed(RowHost host, String text) {
        loading = false;
        if (names.isEmpty()) close();
        changed.run();
        host.message(text);
    }

    List<Row> rows(RowHost host) {
        Context c = host.activity();
        List<Row> rows = new ArrayList<>();
        rows.add(Row.info(folder.isEmpty() ? c.getString(R.string.map_download) : MapCatalog.title(folder),
                c.getString(loading ? R.string.map_list_loading : R.string.map_list_about)));
        rows.add(Row.action(c.getString(R.string.map_back), "", () -> {
            if (loading || folder.isEmpty()) {
                close();
                changed.run();
            } else {
                load(host, MapCatalog.parent(folder));
            }
        }));
        if (loading) return rows;
        for (String name : names) {
            String path = folder + name;
            boolean isFolder = MapCatalog.isFolder(name);
            String about = path.equals(asking) ? c.getString(R.string.map_asking)
                    : isFolder ? c.getString(R.string.map_list_folder) : "";
            rows.add(Row.action(MapCatalog.title(name), about, () -> {
                if (isFolder) load(host, path);
                else askSize(host, path);
            }).enabled(asking == null));
        }
        return rows;
    }

    private void askSize(RowHost host, String path) {
        Context c = host.activity();
        job.cancel();
        asking = path;
        job = host.core().exec().fetch(() -> Https.size(MapCatalog.url(path)), size -> {
            asking = null;
            changed.run();
            if (size <= 0 || size > TransferRules.MAX_BYTES) {
                host.message(c.getString(size <= 0 ? R.string.map_fault_no_size : R.string.map_fault_large));
                return;
            }
            host.confirm(MapCatalog.title(path),
                    c.getString(R.string.map_download_question, TransferRules.megabytes(size)),
                    c.getString(R.string.map_download_yes), () -> {
                        close();
                        auto.byHand(path, size);
                    });
        }, e -> {
            asking = null;
            changed.run();
            host.message(c.getString(R.string.map_no_connection));
        });
        changed.run();
    }
}
