/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.SettingsSection;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Settings of the map: which file, how it is shown, which app navigates. */
final class MapSection implements SettingsSection {
    private static final int PICK = 1;
    private static final long REDRAW_MS = 5000;
    private static final String COPYRIGHT_PAGE = "https://www.openstreetmap.org/copyright";

    /** What a look at a picked file has shown. */
    private static final class Picked {
        boolean direct;
        long size;
    }

    private RowHost host;
    private Cancel storeListener = Cancel.NONE;
    private Cancel transferListener = Cancel.NONE;
    private Cancel question = Cancel.NONE;
    private MapStore open;
    private boolean ran;
    private long drawnAt;
    private Cancel autoListener = Cancel.NONE;
    /** Size of the saved online map; -1 until it has been counted. */
    private long savedBytes = -1;
    private Cancel counting = Cancel.NONE;
    private final AutoMap auto;
    private final MapChooser chooser;

    MapSection(AutoMap auto) {
        this.auto = auto;
        chooser = new MapChooser(auto, this::refresh);
    }

    @Override
    public String id() {
        return "map";
    }

    @Override
    public int titleRes() {
        return R.string.map_title;
    }

    @Override
    public int iconRes() {
        return R.drawable.map_icon;
    }

    @Override
    public int order() {
        return 100;
    }

    @Override
    public List<Row> rows(RowHost host) {
        watch(host);
        Context c = host.activity();
        MapStore store = open;
        MapTransfer transfer = store.transfer;
        if (chooser.isOpen()) return chooser.rows(host);
        List<Row> rows = new ArrayList<>();
        rows.add(Row.info(c.getString(R.string.map_current), current(c, store)));
        rows.add(Row.toggle(c.getString(R.string.map_auto), auto(c, transfer), MapKeys.AUTO).onChanged(() -> {
            if (host.core().settings().get(MapKeys.AUTO)) auto.goOn();
            else auto.stopOwn();
            refresh();
        }));
        PendingMap half = auto.interrupted();
        if (transfer.running()) {
            rows.add(Row.action(c.getString(R.string.map_stop), progress(c, transfer), auto::stop));
        } else if (half != null || auto.phase() == AutoRules.Phase.STOPPED) {
            rows.add(Row.action(c.getString(R.string.map_go_on), half == null ? ""
                    : c.getString(R.string.map_go_on_about, MapCatalog.title(half.path),
                            TransferRules.megabytes(half.size)), auto::goOn));
        }
        rows.add(Row.action(c.getString(R.string.map_pick), c.getString(R.string.map_pick_about),
                () -> pick(host)).enabled(!transfer.running()));
        if (!transfer.running()) {
            String about = transfer.fault() != null ? c.getString(MapTexts.transfer(transfer.fault()))
                    : c.getString(R.string.map_download_about);
            rows.add(Row.action(c.getString(R.string.map_download), about, () -> chooser.load(host, "")));
        }
        MapKeys.Source source = host.core().settings().get(MapKeys.SOURCE);
        if (source != MapKeys.Source.NONE) {
            boolean own = source != MapKeys.Source.PICKED;
            rows.add(Row.action(c.getString(own ? R.string.map_delete : R.string.map_forget),
                    c.getString(own ? R.string.map_delete_about : R.string.map_forget_about),
                    () -> host.confirm(c.getString(own ? R.string.map_delete : R.string.map_forget),
                            c.getString(own ? R.string.map_delete_about : R.string.map_forget_about),
                            c.getString(own ? R.string.map_delete_yes : R.string.map_forget_yes),
                            () -> {
                                if (source == MapKeys.Source.DOWNLOADED) {
                                    host.core().settings().set(MapKeys.NOT_WANTED,
                                            host.core().settings().get(MapKeys.REGION));
                                }
                                store.choose(MapKeys.Source.NONE, "");
                                auto.again();
                            })).enabled(!transfer.running()));
        }
        rows.add(Row.toggle(c.getString(R.string.map_online), c.getString(R.string.map_online_about), MapKeys.ONLINE));
        saved(host, rows, store);
        rows.add(Row.choice(c.getString(R.string.map_orientation), "", MapKeys.ORIENTATION,
                Arrays.asList(MapKeys.Orientation.HEADING_UP, MapKeys.Orientation.NORTH_UP),
                Arrays.asList(c.getString(R.string.map_heading_up), c.getString(R.string.map_north_up))));
        rows.add(Row.app(c.getString(R.string.map_navigation_app), c.getString(R.string.map_navigation_about),
                MapKeys.NAVIGATION_APP, MapSection::looksLikeNavigation));
        rows.add(Row.action(c.getString(R.string.map_credit), c.getString(R.string.map_credit_about), () -> {
            if (!Launch.start(c, new Intent(Intent.ACTION_VIEW, Uri.parse(COPYRIGHT_PAGE)))) {
                host.message(COPYRIGHT_PAGE);
            }
        }));
        return rows;
    }

    private void saved(RowHost host, List<Row> rows, MapStore store) {
        Context c = host.activity();
        if (savedBytes < 0) {
            counting.cancel();
            counting = host.core().exec().load(store.online.disk::bytes, size -> {
                savedBytes = size;
                refresh();
            }, e -> { });
            return;
        }
        if (savedBytes == 0) return;
        String size = TransferRules.megabytes(savedBytes);
        rows.add(Row.action(c.getString(R.string.map_saved), c.getString(R.string.map_saved_about, size),
                () -> host.confirm(c.getString(R.string.map_saved), c.getString(R.string.map_saved_question),
                        c.getString(R.string.map_delete_yes), () -> {
                            store.clearOnline();
                            savedBytes = 0;
                            refresh();
                        })));
    }

    /** What the app does by itself just now, in one line. */
    private String auto(Context c, MapTransfer t) {
        switch (auto.phase()) {
            case LOADING:
                return c.getString(R.string.map_auto_loading, MapCatalog.title(t.path()));
            case INTERNET:
                return c.getString(R.string.map_auto_internet);
            case LOOKING:
                return c.getString(R.string.map_auto_looking);
            case DONE:
                return c.getString(R.string.map_auto_done);
            case OWN_MAP:
                return c.getString(R.string.map_auto_own);
            case STOPPED:
                return c.getString(R.string.map_auto_stopped);
            case NOT_OFFERED:
                return c.getString(R.string.map_auto_not_offered);
            case UNREADABLE:
                return c.getString(R.string.map_auto_unreadable);
            case TOO_LARGE:
                return c.getString(R.string.map_auto_large);
            case NO_SPACE:
                return c.getString(R.string.map_fault_space);
            case LATER:
                return c.getString(R.string.map_auto_later);
            default:
                return c.getString(R.string.map_auto_about);
        }
    }

    /** Opens the file while this page is visible, so that a problem with it can be shown here. */
    private void watch(RowHost now) {
        host = now;
        if (open != null) return;
        open = MapStore.get(now.core());
        open.acquire(this, () -> { });
        storeListener = open.listen(this::refresh);
        transferListener = open.transfer.listen(() -> {
            // Drawing the page again takes the line away under the finger, so not each second.
            MapTransfer t = open.transfer;
            long at = Core.elapsed();
            if (t.running() == ran && ran && at - drawnAt < REDRAW_MS) return;
            ran = t.running();
            drawnAt = at;
            refresh();
        });
        autoListener = auto.listen(this::refresh);
    }

    @Override
    public void onLeave() {
        storeListener.cancel();
        transferListener.cancel();
        autoListener.cancel();
        question.cancel();
        counting.cancel();
        savedBytes = -1;
        chooser.close();
        if (open != null) open.release(this);
        open = null;
        host = null;
    }

    private void refresh() {
        if (host != null) host.refresh();
    }

    private static String current(Context c, MapStore store) {
        MapKeys.Source source = Core.get(c).settings().get(MapKeys.SOURCE);
        if (source == MapKeys.Source.NONE) return c.getString(R.string.map_current_none);
        if (store.state() == MapStore.State.FAILED) return c.getString(MapTexts.open(store.fault()));
        if (store.header() == null) return c.getString(R.string.map_opening);
        String size = TransferRules.megabytes(store.fileSize());
        if (source == MapKeys.Source.DOWNLOADED) {
            String region = MapCatalog.title(Core.get(c).settings().get(MapKeys.REGION));
            return c.getString(R.string.map_current_downloaded, region, size);
        }
        return c.getString(source == MapKeys.Source.COPIED ? R.string.map_current_copied
                : R.string.map_current_picked, size);
    }

    private static String progress(Context c, MapTransfer t) {
        int p = t.percent();
        return p < 0 ? c.getString(R.string.map_progress, TransferRules.megabytes(t.doneBytes()))
                : c.getString(R.string.map_progress_percent, p,
                        TransferRules.megabytes(t.doneBytes()), TransferRules.megabytes(t.totalBytes()));
    }

    private void pick(RowHost host) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (intent.resolveActivity(host.activity().getPackageManager()) == null) {
            host.message(host.activity().getString(R.string.map_no_picker));
            return;
        }
        host.startForResult(intent, PICK);
    }

    @Override
    public void onResult(RowHost host, int code, int resultCode, Intent data) {
        if (code != PICK || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String text = uri.toString();
        if (!ContentResolver.SCHEME_CONTENT.equals(uri.getScheme()) || text.length() > 4000) {
            host.message(host.activity().getString(R.string.map_fault_access));
            return;
        }
        watch(host);
        ContentResolver resolver = host.core().app().getContentResolver();
        boolean lasting = false;
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            lasting = true;
        } catch (SecurityException e) {
            // This source gives access only for now. The file can still be copied.
        }
        boolean keep = lasting;
        MapStore store = open;
        Context c = host.activity();
        question.cancel();
        question = host.core().exec().load(() -> look(resolver, uri), picked -> {
            if (picked.direct && keep) store.choose(MapKeys.Source.PICKED, text);
            else offerCopy(host, store, uri, picked.size);
        }, e -> {
            if (keep) drop(resolver, uri);
            host.message(c.getString(e instanceof MapFormatException
                    ? MapTexts.open(((MapFormatException) e).code) : R.string.map_fault_access));
        });
    }

    private static void offerCopy(RowHost host, MapStore store, Uri uri, long size) {
        Context c = host.activity();
        String text = size > 0 ? c.getString(R.string.map_copy_about_size, TransferRules.megabytes(size))
                : c.getString(R.string.map_copy_about);
        host.confirm(c.getString(R.string.map_copy), text, c.getString(R.string.map_copy_yes),
                () -> store.transfer.copy(uri, size));
    }

    private static void drop(ContentResolver resolver, Uri uri) {
        try {
            resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException e) {
            // Nothing to give back.
        }
    }

    /** In the background. Checks the header at once when the file can be read directly. */
    private static Picked look(ContentResolver resolver, Uri uri) throws IOException {
        Picked p = new Picked();
        try (ParcelFileDescriptor fd = resolver.openFileDescriptor(uri, "r")) {
            if (fd == null) throw new IOException("no file");
            p.size = FdBytes.size(fd);
            p.direct = p.size >= 0;
            if (p.direct) MapHeader.read(new FdBytes(fd));
        } catch (SecurityException e) {
            throw new IOException("no access");
        }
        return p;
    }

    /** Puts likely apps first in the list; the user decides. */
    static int looksLikeNavigation(String label, String packageName) {
        String all = (label + " " + packageName).toLowerCase(Locale.ROOT);
        int score = 0;
        for (String word : new String[]{"navi", "maps", "waze", "osmand", "organic", "sygic", "igo", "here"}) {
            if (all.contains(word)) score++;
        }
        return score;
    }
}
