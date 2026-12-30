/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.content.ContentResolver;
import android.net.Uri;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Https;
import com.hadesvault.nexusdrive.core.Listeners;
import com.hadesvault.nexusdrive.core.Reversing;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Brings a map into the app's own folder, by download or by copy. One at a time. The new file gets its final
 * name only after it is complete and its header is valid. A download that was interrupted stays, with a note about it,
 * and can go on later; everything else that is not complete is deleted. Methods: main thread only.
 */
final class MapTransfer {
    private static final long TELL_MS = 1000;
    private static final int BLOCK = 64 * 1024;
    private static final String INCOMING = "incoming.map";
    private static final String COPY = "copy.map";
    private static final String NOTE = "incoming.txt";
    /** From versions that knew only one downloaded map. */
    private static final String OLD_DOWNLOAD = "downloaded.map";
    /** A half map that nobody has gone on with for so long is only in the way. */
    private static final long NOTE_MS = 30L * 24 * 3600_000;

    private interface Body {
        void fetch(File target) throws IOException;
    }

    private final Core core;
    private final Consumer<MapKeys.Source> finished;
    private final Listeners listeners = new Listeners();
    /** Held by the background thread while it uses the incoming file. */
    private final AtomicBoolean busy = new AtomicBoolean();
    private Cancel job = Cancel.NONE;
    private boolean running;
    private String fault;
    private long total;
    private String region = "";
    private volatile long done;
    private volatile long toldMs;

    MapTransfer(Core core, Consumer<MapKeys.Source> finished) {
        this.core = core;
        this.finished = finished;
    }

    boolean running() {
        return running;
    }

    /** Why the last one failed, as a fixed code, or null. */
    String fault() {
        return fault;
    }

    int percent() {
        return TransferRules.percent(done, total);
    }

    /** Of the whole file, or -1. */
    long totalBytes() {
        return total;
    }

    long doneBytes() {
        return done;
    }

    /** Called when the state changes and about once a second while it runs. */
    Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    /** Path of the map that is being loaded or was loaded last; "" for a copy. */
    String path() {
        return region;
    }

    /** The user's own file that was copied into the app. */
    static File own(File folder) {
        return new File(folder, "own.map");
    }

    /** In the background. The file of a downloaded map, or null. Gives the file of an older version its new name. */
    static File downloaded(File folder, String path) {
        File old = new File(folder, OLD_DOWNLOAD);
        if (old.isFile()) {
            try {
                if (path.isEmpty() || !old.renameTo(new File(folder, MapShelf.name(path, true)))) old.delete();
            } catch (IllegalArgumentException e) {
                old.delete();
            }
        }
        return MapShelf.file(folder, path);
    }

    static File folder(Core core) {
        return new File(core.app().getFilesDir(), "maps");
    }

    /**
     * Loads a map, or goes on with it when a part of it is there already.
     *
     * @param map what the user has agreed to after seeing the size, or what AutoMap has found
     */
    void download(PendingMap map) {
        String url = MapCatalog.url(map.path);
        if (running) return;
        region = map.path;
        String inUse = core.settings().get(MapKeys.REGION);
        start(MapKeys.Source.DOWNLOADED, INCOMING, map.size, target -> {
            File folder = target.getParentFile();
            PendingMap before = pending(folder);
            if (before == null || !before.path.equals(map.path)) Https.forget(target);
            for (MapShelf.Item i : MapShelf.tooMany(MapShelf.items(folder), inUse, map.size, MapShelf.MOST_BYTES)) {
                i.file.delete();
            }
            long missing = Math.max(1, map.size - Https.waiting(target));
            String no = TransferRules.refuse(map.size, folder.getUsableSpace() + map.size - missing,
                    map.byHand ? TransferRules.RESERVE : TransferRules.AUTO_RESERVE);
            if (no != null) throw new MapFormatException(no);
            write(folder, map);
            Gentle gentle = new Gentle(Gentle.REAL, () -> Reversing.now() == Reversing.State.YES);
            // The server may have a slightly newer file by now, but not a much larger one.
            Https.download(url, target, map.size + map.size / 10, bytes -> {
                progress(bytes);
                gentle.block();
            });
        }, folder -> new File(folder, MapShelf.name(map.path, map.byHand)));
    }

    /** In the background. The download that was interrupted, or null. */
    static PendingMap pending(File folder) {
        File note = new File(folder, NOTE);
        if (!note.isFile() || note.length() > 1000) return null;
        try {
            return PendingMap.parse(new String(Files.readAllBytes(note.toPath()), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null;
        }
    }

    private static void write(File folder, PendingMap map) throws IOException {
        try (FileOutputStream out = new FileOutputStream(new File(folder, NOTE))) {
            out.write(map.text().getBytes(StandardCharsets.UTF_8));
        }
    }

    /** @param size what the other app says, or -1 */
    void copy(Uri uri, long size) {
        ContentResolver resolver = core.app().getContentResolver();
        region = "";
        start(MapKeys.Source.COPIED, COPY, size, target -> {
            if (size > 0) {
                String no = TransferRules.refuse(size, target.getParentFile().getUsableSpace(), TransferRules.RESERVE);
                if (no != null) throw new MapFormatException(no);
            }
            try (InputStream in = resolver.openInputStream(uri); FileOutputStream out = new FileOutputStream(target)) {
                if (in == null) throw new IOException("no stream");
                copy(in, out, target.getParentFile());
                out.getFD().sync();
            } catch (SecurityException e) {
                throw new IOException("no access");
            }
        }, MapTransfer::own);
    }

    private void copy(InputStream in, FileOutputStream out, File folder) throws IOException {
        byte[] block = new byte[BLOCK];
        long got = 0;
        int n;
        for (int i = 0; (n = in.read(block)) >= 0; i++) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
            got += n;
            if (got > TransferRules.MAX_BYTES) throw new MapFormatException("too_large");
            if (i % 128 == 0 && folder.getUsableSpace() < TransferRules.RESERVE) {
                throw new MapFormatException("no_space");
            }
            out.write(block, 0, n);
            progress(got);
        }
    }

    void stop() {
        if (!running) return;
        job.cancel();
        job = Cancel.NONE;
        end(null);
    }

    private void start(MapKeys.Source source, String name, long size, Body body, UnaryOperator<File> place) {
        if (running) return;
        running = true;
        fault = null;
        total = size;
        done = 0;
        toldMs = 0;
        File folder = folder(core);
        job = core.exec().fetch(() -> {
            // A stopped transfer may need a moment to notice it.
            if (!busy.compareAndSet(false, true)) throw new MapFormatException("busy");
            File incoming = new File(folder, name);
            try {
                if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("folder");
                clean(folder);
                body.fetch(incoming);
                check(incoming);
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                File target = place.apply(folder);
                // The user may have asked for a map that the app had loaded by itself.
                MapShelf.Item twin = MapShelf.item(target);
                if (twin != null) new File(folder, MapShelf.name(twin.path, !twin.byHand)).delete();
                if (!incoming.renameTo(target)) throw new IOException("rename");
                if (source == MapKeys.Source.DOWNLOADED) new File(folder, NOTE).delete();
                return source;
            } catch (MapFormatException e) {
                // Loading the same again would not help.
                if (source == MapKeys.Source.DOWNLOADED && !e.code.equals("no_space")) drop(folder);
                throw e;
            } finally {
                clean(folder);
                busy.set(false);
            }
        }, ok -> {
            if (ok == MapKeys.Source.DOWNLOADED) core.settings().set(MapKeys.REGION, region);
            end(null);
            finished.accept(ok);
        }, e -> end(e instanceof MapFormatException ? ((MapFormatException) e).code : "transfer"));
        listeners.fire();
    }

    private void end(String code) {
        running = false;
        fault = code;
        listeners.fire();
    }

    /** Runs in the background. */
    private void progress(long bytes) {
        done = bytes;
        long now = Core.elapsed();
        if (now - toldMs < TELL_MS) return;
        toldMs = now;
        core.exec().main(() -> {
            if (running) listeners.fire();
        });
    }

    private static void check(File file) throws IOException {
        try (FdBytes bytes = MapStore.open(file)) {
            MapHeader.read(bytes);
        }
    }

    /** Deletes what a killed app has left behind. In the background; does nothing during a transfer. */
    void cleanUp() {
        if (!busy.compareAndSet(false, true)) return;
        try {
            File folder = folder(core);
            clean(folder);
            long age = System.currentTimeMillis() - new File(folder, NOTE).lastModified();
            if (pending(folder) == null || age > NOTE_MS) drop(folder);
        } finally {
            busy.set(false);
        }
    }

    private static void clean(File folder) {
        new File(folder, INCOMING).delete();
        new File(folder, COPY).delete();
    }

    /** Deletes the interrupted download too. */
    private static void drop(File folder) {
        new File(folder, NOTE).delete();
        Https.forget(new File(folder, INCOMING));
    }
}
