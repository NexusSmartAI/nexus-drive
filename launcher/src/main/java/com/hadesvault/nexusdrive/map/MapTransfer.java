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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Brings a map into the app's own folder, by download or by copy. One at a time. The new file gets its final
 * name only after it is complete and its header is valid; otherwise it is deleted. Methods: main thread only.
 */
final class MapTransfer {
    private static final long TELL_MS = 1000;
    private static final int BLOCK = 64 * 1024;
    private static final String INCOMING = "incoming.map";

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

    long doneBytes() {
        return done;
    }

    /** Called when the state changes and about once a second while it runs. */
    Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    static File file(File folder, MapKeys.Source source) {
        return new File(folder, source == MapKeys.Source.DOWNLOADED ? "downloaded.map" : "own.map");
    }

    static File folder(Core core) {
        return new File(core.app().getFilesDir(), "maps");
    }

    /** Starts only after the user has seen the size and agreed. The path is one of MapCatalog. */
    void download(String path, long size) {
        String url = MapCatalog.url(path);
        if (running) return;
        region = path;
        start(MapKeys.Source.DOWNLOADED, size, target -> {
            String no = TransferRules.refuse(size, target.getParentFile().getUsableSpace());
            if (no != null) throw new MapFormatException(no);
            // The server may have a slightly newer file by now, but not a much larger one.
            Https.download(url, target, size + size / 10, this::progress);
        });
    }

    /** @param size what the other app says, or -1 */
    void copy(Uri uri, long size) {
        ContentResolver resolver = core.app().getContentResolver();
        start(MapKeys.Source.COPIED, size, target -> {
            if (size > 0) {
                String no = TransferRules.refuse(size, target.getParentFile().getUsableSpace());
                if (no != null) throw new MapFormatException(no);
            }
            try (InputStream in = resolver.openInputStream(uri); FileOutputStream out = new FileOutputStream(target)) {
                if (in == null) throw new IOException("no stream");
                copy(in, out, target.getParentFile());
                out.getFD().sync();
            } catch (SecurityException e) {
                throw new IOException("no access");
            }
        });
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

    private void start(MapKeys.Source source, long size, Body body) {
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
            File incoming = new File(folder, INCOMING);
            try {
                if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("folder");
                clean(folder);
                body.fetch(incoming);
                check(incoming);
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
                if (!incoming.renameTo(file(folder, source))) throw new IOException("rename");
                return source;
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
            clean(folder(core));
        } finally {
            busy.set(false);
        }
    }

    private static void clean(File folder) {
        new File(folder, INCOMING).delete();
        new File(folder, INCOMING + ".part").delete();
    }
}
