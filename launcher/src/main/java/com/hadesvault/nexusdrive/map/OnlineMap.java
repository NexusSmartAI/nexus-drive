/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Https;

import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * The online map: standard pieces of 256 pixels from openstreetmap.org. Its rules for apps are obeyed here and in
 * OnlineTiles: an own name in the request, two lines at most, nothing loaded in advance, everything kept on the disk.
 */
final class OnlineMap implements OnlineTiles.Env {
    interface Memory {
        boolean has(long key);

        void put(long key, Tile tile);
    }

    static final int PIXELS = 256;
    static final int MAX_ZOOM = 19;
    private static final long DISK_LIMIT = 100L * TransferRules.MB;
    private static final int LARGEST_SIDE = 512;

    final OnlineTiles tiles = new OnlineTiles(this, TilePlan.MAX_TILES);
    final TileDisk disk;
    private final Core core;
    private final Exec.Lane lane;
    private final MapTransfer transfer;
    private final Memory memory;

    OnlineMap(Core core, Exec.Lane lane, MapTransfer transfer, Memory memory) {
        this.core = core;
        this.lane = lane;
        this.transfer = transfer;
        this.memory = memory;
        disk = new TileDisk(new File(core.app().getCacheDir(), "map-tiles"), DISK_LIMIT);
    }

    static String url(long key) {
        return "https://tile.openstreetmap.org/" + TileKey.zoom(key) + "/" + TileKey.x(key) + "/" + TileKey.y(key)
                + ".png";
    }

    @Override
    public boolean on() {
        return core.settings().get(MapKeys.ONLINE);
    }

    @Override
    public int lines() {
        // The weather must find a free thread too.
        return transfer.running() ? 1 : OnlineTiles.MAX_LINES;
    }

    @Override
    public long elapsed() {
        return Core.elapsed();
    }

    @Override
    public Cancel later(long delayMs, Runnable r) {
        return core.exec().later(delayMs, r);
    }

    @Override
    public boolean ready(long key) {
        return memory.has(key);
    }

    @Override
    public void read(long key, Consumer<OnlineTiles.Disk> done) {
        Cancel started = lane.run(() -> {
            Tile tile = null;
            try {
                TileDisk.Saved s = disk.read(key);
                if (s != null) tile = tile(s);
                if (s != null && tile == null) disk.remove(key);
            } catch (RuntimeException | OutOfMemoryError e) {
                core.report("map_tile_disk", e);
            }
            Tile found = tile;
            core.exec().main(() -> {
                if (found != null) memory.put(key, found);
                done.accept(found == null ? OnlineTiles.Disk.NONE
                        : found.old(System.currentTimeMillis()) ? OnlineTiles.Disk.OLD : OnlineTiles.Disk.FRESH);
            });
        });
        if (started == Cancel.NONE) core.exec().main(() -> done.accept(OnlineTiles.Disk.NONE));
    }

    @Override
    public void load(long key, Consumer<OnlineTiles.Net> done) {
        core.exec().fetch(() -> loadNow(key), tile -> {
            if (tile != null) memory.put(key, tile);
            done.accept(tile == null ? OnlineTiles.Net.MISSING : OnlineTiles.Net.OK);
        }, e -> done.accept(result(e)));
    }

    /** In the background. Null when the answer was no picture. */
    private Tile loadNow(long key) throws IOException {
        TileDisk.Saved before = disk.read(key);
        Https.Page page = Https.page(url(key), TileDisk.MAX_IMAGE, before == null ? "" : before.etag,
                before == null ? "" : before.modified);
        long now = System.currentTimeMillis();
        TileDisk.Saved s = new TileDisk.Saved(page.body == null ? before.image : page.body, now,
                TileDisk.due(now, page.keepMs), page.etag.isEmpty() && page.body == null ? before.etag : page.etag,
                page.modified.isEmpty() && page.body == null ? before.modified : page.modified);
        Tile tile = tile(s);
        if (tile == null) {
            disk.remove(key);
            return null;
        }
        try {
            disk.write(key, s);
        } catch (IOException e) {
            // A full disk must not stop the map: this piece is then only in the memory.
        }
        return tile;
    }

    static OnlineTiles.Net result(Exception e) {
        if (!(e instanceof Https.Refused)) return OnlineTiles.Net.NO_LINE;
        int code = ((Https.Refused) e).code;
        return code == 404 || code == 410 || code == 400 ? OnlineTiles.Net.MISSING : OnlineTiles.Net.REFUSED;
    }

    private static Tile tile(TileDisk.Saved s) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(s.image, 0, s.image.length, o);
        if (o.outWidth < 1 || o.outWidth != o.outHeight || o.outWidth > LARGEST_SIDE) return null;
        o.inJustDecodeBounds = false;
        o.inPreferredConfig = Bitmap.Config.RGB_565;
        o.inDither = true;
        Bitmap b = BitmapFactory.decodeByteArray(s.image, 0, s.image.length, o);
        return b == null ? null : new Tile(b, s.loaded, s.due);
    }
}
