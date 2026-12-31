/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Paint;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Listeners;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.Ui;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Locale;

/**
 * The open map file, the online map and the finished tiles, shared by the widget and the full screen map. The file is
 * open only while a map is visible: Android ends apps that hold a file on a memory card or USB stick that is removed.
 * Main thread only, except where noted.
 */
final class MapStore {
    enum State { NONE, OPENING, READY, FAILED }

    private static final int SPARE_BITMAPS = 3;
    private static final int SMALL = 128;
    /** After a lack of memory a tile stays empty for so long; then it is drawn again if it is still needed. */
    private static final long EMPTY_MS = 30000;
    private static final int TRIM_LOW = 10;
    private static final int TRIM_CRITICAL = 15;
    private static final int TRIM_BACKGROUND = 40;
    private static MapStore instance;

    final MapTransfer transfer;
    final OnlineMap online;
    final int tilePixels;
    /**
     * The names in the pictures of the online map are small. So the picture of the next coarser level is used, twice as
     * large, except on fine screens, where everything is enlarged already.
     */
    final int onlineLift;
    /** More tiles than this do not fit into the cache at once. */
    final int maxTiles;

    private final Core core;
    private final Exec.Lane lane;
    private final Listeners changed = new Listeners();
    private final TileCache<Tile> cache;
    private final int tileBytes;
    private final ArrayDeque<Bitmap> spare = new ArrayDeque<>();
    private final long[] wanted = new long[TilePlan.MAX_TILES];
    private int wantedCount;
    private final long[] wantedOnline = new long[TilePlan.MAX_TILES];
    private Object owner;
    private Runnable ready;
    private int users;
    private State state = State.NONE;
    private String fault = "";
    private MapHeader header;
    private Cover cover;
    /** A file on a memory card or USB stick may come back by itself. */
    private final Retry reopen;
    private String openName = "";
    private int generation;
    private boolean drawing;
    private long failures;
    private long drawn;

    // Used only on the lane's thread.
    private FdBytes laneBytes;
    private MapFile laneFile;
    private Scene laneScene;
    private TilePainter lanePainter;
    private Paint lanePaint;

    static MapStore get(Core core) {
        if (instance == null) instance = new MapStore(core);
        return instance;
    }

    private MapStore(Core core) {
        this.core = core;
        lane = core.exec().lane("map", 32);
        transfer = new MapTransfer(core, source -> choose(source, ""));
        Context app = core.app();
        float density = app.getResources().getDisplayMetrics().density;
        tilePixels = density < 1.25f ? 256 : density < 1.9f ? 384 : 512;
        onlineLift = tilePixels < 512 ? 1 : 0;
        tileBytes = tilePixels * tilePixels * 2;
        ActivityManager am = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
        long budget = (am == null ? 64 : am.getMemoryClass()) * (long) TransferRules.MB / 8;
        // Spare bitmaps and the one being drawn count too.
        long limit = Math.max(tileBytes * 6L, budget - (SPARE_BITMAPS + 1L) * tileBytes);
        maxTiles = (int) Math.min(TilePlan.MAX_TILES, limit / tileBytes);
        cache = new TileCache<>(limit, this::dropped);
        reopen = new Retry(core.exec()::later, 5000, 15000, 60000, 5 * 60000);
        online = new OnlineMap(core, lane, transfer, new OnlineMap.Memory() {
            @Override
            public boolean has(long key) {
                return cache.get(key) != null;
            }

            @Override
            public void put(long key, Tile tile) {
                cache.put(key, tile, tile.bitmap.getByteCount());
                if (ready != null) ready.run();
            }
        });
    }

    /** For Registry.cache: does not create the store only to empty it. */
    static void trimIfUsed(int level) {
        if (instance != null) instance.trim(level);
    }

    static void collectIfUsed(DiagnosticsSource.Out out) {
        if (instance != null) instance.collect(out);
        else out.flag("used", false);
    }

    State state() {
        return state;
    }

    /** Fixed code of the last fault while the state is FAILED. */
    String fault() {
        return fault;
    }

    /** Null unless READY. */
    MapHeader header() {
        return state == State.READY ? header : null;
    }

    /** Whether the online map may help now. While the file is being opened it is not known yet where it is needed. */
    boolean onlineAllowed() {
        return state != State.OPENING;
    }

    /** How much of the tile the open file covers; see Cover. */
    int cover(long key) {
        return cover == null || state != State.READY ? Cover.NONE
                : cover.of(TileKey.zoom(key), TileKey.x(key), TileKey.y(key));
    }

    /** The open file would show this place after zooming in. */
    boolean tooFar(MapCamera camera) {
        return cover != null && state == State.READY && cover.tooFar(camera.zoom, camera.x, camera.y);
    }

    Cancel listen(Runnable r) {
        return changed.add(r);
    }

    /** A map became visible. Call release() with the same object when it is hidden. */
    void acquire(Object user, Runnable tileReady) {
        users++;
        owner = user;
        ready = tileReady;
        wantedCount = 0;
        online.tiles.stop();
        if (state != State.READY && state != State.OPENING) open(false);
    }

    void release(Object user) {
        users = Math.max(0, users - 1);
        if (owner == user) {
            owner = null;
            ready = null;
            wantedCount = 0;
            online.tiles.stop();
        }
        if (users == 0) closeFile(State.NONE, "");
    }

    /** Uses another map from now on. */
    void choose(MapKeys.Source source, String uri) {
        String old = core.settings().get(MapKeys.PICKED_URI);
        core.settings().set(MapKeys.SOURCE, source);
        core.settings().set(MapKeys.PICKED_URI, uri);
        if (!old.isEmpty() && !old.equals(uri)) forget(old);
        closeFile(State.NONE, "");
        cache.clear();
        openName = "";
        File folder = MapTransfer.folder(core);
        String region = core.settings().get(MapKeys.REGION);
        lane.run(() -> {
            // Maps are large: a file of the user's own takes the place of all others.
            if (source != MapKeys.Source.COPIED) MapTransfer.own(folder).delete();
            if (source == MapKeys.Source.DOWNLOADED) return;
            MapTransfer.downloaded(folder, region);
            for (MapShelf.Item i : MapShelf.items(folder)) {
                if (source != MapKeys.Source.NONE || i.path.equals(region)) i.file.delete();
            }
        });
        if (users > 0) open(false);
        changed.fire();
    }

    /** Another of the downloaded maps from now on. */
    void use(String path) {
        core.settings().set(MapKeys.REGION, path);
        choose(MapKeys.Source.DOWNLOADED, "");
    }

    private void forget(String uri) {
        try {
            core.app().getContentResolver().releasePersistableUriPermission(Uri.parse(uri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException e) {
            // Android has already withdrawn it.
        }
    }

    /** @param quiet keeps the present message until the result is known */
    private void open(boolean quiet) {
        MapKeys.Source source = core.settings().get(MapKeys.SOURCE);
        String uri = core.settings().get(MapKeys.PICKED_URI);
        int mine = ++generation;
        if (source == MapKeys.Source.NONE) {
            set(State.NONE, "");
            lane.run(transfer::cleanUp);
            return;
        }
        if (!quiet) set(State.OPENING, "");
        // A listener that failed may have ended its use of the map; then nobody would close the file.
        if (mine != generation) return;
        Cancel started = lane.run(() -> {
            transfer.cleanUp();
            String code;
            try {
                openInLane(source, uri);
                MapHeader h = laneFile.header;
                String name = source + " " + uri + " " + h.created + " " + h.fileSize;
                core.exec().main(() -> opened(mine, h, name));
                return;
            } catch (MapFormatException e) {
                code = e.code;
            } catch (IOException e) {
                code = "not_found";
            } catch (SecurityException e) {
                code = "no_access";
            } catch (RuntimeException | OutOfMemoryError e) {
                core.report("map_open", e);
                code = "open_failed";
            }
            closeInLane();
            String fixed = code;
            core.exec().main(() -> {
                if (mine == generation) set(State.FAILED, fixed);
            });
        });
        if (started == Cancel.NONE) set(State.FAILED, "busy");
    }

    private void opened(int mine, MapHeader h, String name) {
        if (mine != generation) return;
        if (!name.equals(openName)) cache.clear();
        openName = name;
        header = h;
        cover = new Cover(h);
        set(State.READY, "");
        pump();
    }

    private void closeFile(State next, String code) {
        generation++;
        header = null;
        cover = null;
        lane.run(this::closeInLane);
        set(next, code);
    }

    private void set(State next, String code) {
        boolean same = state == next && fault.equals(code);
        state = next;
        fault = code;
        if (next == State.FAILED && users > 0) reopen.soon(() -> open(true));
        else if (next != State.OPENING) reopen.reset();
        else reopen.cancel();
        if (!same) changed.fire();
    }

    /** Runs on the lane. */
    private void openInLane(MapKeys.Source source, String uri) throws IOException {
        closeInLane();
        if (source == MapKeys.Source.PICKED) {
            laneBytes = open(core.app().getContentResolver(), Uri.parse(uri));
        } else {
            File folder = MapTransfer.folder(core);
            File file = source == MapKeys.Source.COPIED ? MapTransfer.own(folder)
                    : MapTransfer.downloaded(folder, core.settings().get(MapKeys.REGION));
            if (file == null) throw new IOException("no file");
            laneBytes = open(file);
            MapShelf.used(file, System.currentTimeMillis());
        }
        laneFile = new MapFile(laneBytes);
        laneScene = new Scene(laneFile.header, "en");
    }

    private void closeInLane() {
        FdBytes old = laneBytes;
        laneBytes = null;
        laneFile = null;
        laneScene = null;
        if (old == null) return;
        try {
            old.close();
        } catch (IOException e) {
            // It was only read.
        }
    }

    /** In the background. */
    static FdBytes open(File file) throws IOException {
        return new FdBytes(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY));
    }

    /** In the background. */
    static FdBytes open(ContentResolver resolver, Uri uri) throws IOException {
        ParcelFileDescriptor fd = resolver.openFileDescriptor(uri, "r");
        if (fd == null) throw new IOException("no file");
        return new FdBytes(fd);
    }

    /** The finished tile or null. Allocates nothing. */
    Tile tile(long key) {
        return cache.get(key);
    }

    /**
     * Tells which tiles the visible map needs, most important first. Tiles of the online map may also be old ones that
     * are shown already. Replaces the last wish.
     */
    void want(Object user, long[] keys, int count) {
        if (user != owner) return;
        wantedCount = 0;
        int pictures = 0;
        for (int i = 0; i < count; i++) {
            if (!TileKey.isOnline(keys[i])) {
                if (wantedCount < wanted.length) wanted[wantedCount++] = keys[i];
            } else if (pictures < wantedOnline.length) {
                // Several places on the screen can lie in the same picture.
                if (!holds(wantedOnline, pictures, keys[i])) wantedOnline[pictures++] = keys[i];
            }
        }
        pump();
        online.tiles.want(wantedOnline, pictures);
    }

    private static boolean holds(long[] keys, int count, long key) {
        for (int i = 0; i < count; i++) {
            if (keys[i] == key) return true;
        }
        return false;
    }

    /** Draws one tile at a time, so that there is never a queue of tiles that nobody needs any more. */
    private void pump() {
        if (drawing || state != State.READY) return;
        for (int i = 0; i < wantedCount; i++) {
            if (cache.get(wanted[i]) == null) {
                start(wanted[i]);
                return;
            }
        }
    }

    private void start(long key) {
        // Filled on the lane when there is no old one, so that a lack of memory costs one tile and not the app.
        Bitmap[] target = {spare.poll()};
        int mine = generation;
        drawing = true;
        Cancel started = lane.run(() -> {
            Tile tile = null;
            String broken = null;
            boolean noMemory = false;
            try {
                tile = laneFile == null ? null : draw(key, target);
            } catch (MapFormatException e) {
                // A damaged tile: leave it empty and go on with the others.
                tile = new Tile(null, MapColors.of(TileKey.theme(key)).outside, Tile.NO_LABELS);
                countFailure();
            } catch (IOException e) {
                broken = "read_failed";
            } catch (RuntimeException | OutOfMemoryError e) {
                noMemory = e instanceof OutOfMemoryError;
                core.report("map_tile", e);
                if (laneFile != null) laneFile.trim();
                tile = new Tile(null, MapColors.of(TileKey.theme(key)).outside, Tile.NO_LABELS);
                countFailure();
            }
            Tile result = tile;
            String fixed = broken;
            boolean again = noMemory;
            core.exec().main(() -> {
                finished(mine, key, target[0], result, fixed);
                if (again) core.exec().later(EMPTY_MS, () -> drawAgain(key, result));
            });
        });
        if (started == Cancel.NONE) {
            drawing = false;
            keep(target[0]);
        }
    }

    private void countFailure() {
        core.exec().main(() -> failures++);
    }

    private void finished(int mine, long key, Bitmap bitmap, Tile tile, String broken) {
        drawing = false;
        boolean current = mine == generation;
        if (tile == null || tile.bitmap == null || !current) keep(bitmap);
        if (current && broken != null) {
            closeFile(State.FAILED, broken);
            return;
        }
        if (current && tile != null) {
            drawn++;
            cache.put(key, tile, tile.bitmap == null ? SMALL : tileBytes);
            if (ready != null) ready.run();
        }
        pump();
    }

    private void drawAgain(long key, Tile empty) {
        cache.remove(key, empty);
        // The next frame asks for it if it is still on the screen.
        if (ready != null) ready.run();
    }

    /** Runs on the lane. */
    private Tile draw(long key, Bitmap[] target) throws IOException {
        int zoom = TileKey.zoom(key);
        MapColors colors = MapColors.of(TileKey.theme(key));
        Scene scene = laneScene;
        scene.begin(zoom, TileKey.x(key), TileKey.y(key), tilePixels);
        if (!laneFile.read(zoom, TileKey.x(key), TileKey.y(key), scene)) {
            return Tile.hole(colors.outside);
        }
        scene.end();
        if (scene.onlySea()) return new Tile(null, colors.sea, Tile.NO_LABELS);
        if (scene.shapes() == 0 && scene.labels.isEmpty()) return new Tile(null, colors.land, Tile.NO_LABELS);
        if (lanePainter == null) {
            lanePainter = new TilePainter(tilePixels);
            lanePaint = new Paint();
        }
        if (target[0] == null) target[0] = Bitmap.createBitmap(tilePixels, tilePixels, Bitmap.Config.RGB_565);
        lanePainter.draw(target[0], scene, colors, zoom);
        Label[] labels = scene.labels.toArray(new Label[0]);
        for (Label l : labels) {
            lanePaint.setTextSize(labelSize(core.app(), l.kind));
            l.width = lanePaint.measureText(l.text);
        }
        scene.trim();
        return new Tile(target[0], colors.land, labels);
    }

    static float labelSize(Context c, Kind kind) {
        return Ui.sp(c, kind == Kind.CITY ? 22 : kind == Kind.TOWN ? 20 : Ui.TEXT_MIN);
    }

    private void dropped(Tile tile) {
        if (tile.bitmap != null && !tile.online) keep(tile.bitmap);
    }

    private void keep(Bitmap bitmap) {
        if (bitmap != null && spare.size() < SPARE_BITMAPS) spare.add(bitmap);
    }

    /** Levels of ComponentCallbacks2.onTrimMemory. */
    private void trim(int level) {
        if (level >= TRIM_BACKGROUND || level == TRIM_CRITICAL || level == TRIM_LOW) {
            cache.clear();
            lane.run(() -> {
                if (laneFile != null) laneFile.trim();
                lanePainter = null;
            });
        } else {
            cache.shrink(cache.bytes() / 2);
        }
        spare.clear();
    }

    /** Deletes the saved pieces of the online map. */
    void clearOnline() {
        cache.clear();
        lane.run(online.disk::clear);
        online.tiles.again();
    }

    /** Bytes of the open map, or 0. */
    long fileSize() {
        return header == null ? 0 : header.fileSize;
    }

    private void collect(DiagnosticsSource.Out out) {
        out.flag("used", true);
        out.code("source", core.settings().get(MapKeys.SOURCE).name().toLowerCase(Locale.ROOT));
        out.code("state", state.name().toLowerCase(Locale.ROOT));
        out.code("fault", fault);
        out.number("format", header == null ? 0 : header.version);
        out.flag("online", online.on());
        out.number("online_failures", online.tiles.failures());
        out.number("file_mb", fileSize() / TransferRules.MB);
        out.number("tile_pixels", tilePixels);
        out.number("tiles_in_memory", cache.count());
        out.number("tile_kb_in_memory", cache.bytes() / 1024);
        out.number("tiles_drawn", drawn);
        out.number("tiles_failed", failures);
        out.flag("transfer_running", transfer.running());
        out.code("transfer_fault", transfer.fault() == null ? "" : transfer.fault());
    }
}
