/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Keeps crash traces in a small private file and remembers crash times for safe mode.
 * Messages of exceptions can hold a position, a song or a VIN, so only those of a few harmless types are kept.
 */
public final class CrashLog {
    static final int MAX_BYTES = 48 * 1024;
    private static final int MAX_FRAMES = 40;
    private static final int MAX_CAUSES = 5;
    /** Handled faults written per process, so that a repeating fault cannot wear out the storage. */
    private static final int MAX_NOTES = 40;
    private static final Set<String> PLAIN_MESSAGES = new HashSet<>(Arrays.asList(
            "java.lang.NullPointerException",
            "java.lang.ClassCastException",
            "java.lang.IndexOutOfBoundsException",
            "java.lang.ArrayIndexOutOfBoundsException",
            "java.lang.OutOfMemoryError",
            "java.lang.NoSuchMethodError",
            "java.lang.NoClassDefFoundError"));

    private final File log;
    private final File times;
    /** Is there from before the views of safe mode are built until they have been seen. */
    private final File mark;
    private final LongSupplier elapsedMs;
    private int notes;

    CrashLog(File dir, LongSupplier elapsedMs) {
        this.log = new File(dir, "crash.txt");
        this.times = new File(dir, "crash_times.txt");
        this.mark = new File(dir, "safe_start.txt");
        this.elapsedMs = elapsedMs;
    }

    /** A crash that ends the process. Works on the dying thread, on purpose. */
    synchronized void crash(String thread, Throwable t) {
        long[] old = times();
        int keep = Math.min(old.length, SafeMode.CRASHES - 1);
        StringBuilder b = new StringBuilder();
        for (int i = old.length - keep; i < old.length; i++) b.append(old[i]).append('\n');
        b.append(elapsedMs.getAsLong());
        write(times, b.toString());
        append("CRASH in " + thread, t);
    }

    /** A fault that was handled. Uses the disk: call it in the background, or use Core.report(). */
    synchronized void note(String tag, Throwable t) {
        if (notes++ >= MAX_NOTES) return;
        append("handled in " + tag, t);
    }

    enum Start {
        NORMAL,
        /** Home without widgets. */
        SAFE,
        /** Also safe mode did not get as far as its first frame: only a page of Android's own views. */
        PLAIN
    }

    /** How this process has to start. Once for each process; without crashes it only looks whether two files are there. */
    synchronized Start takeStart() {
        // The mark stays: when Android ends this process, the next one is no better.
        if (mark.exists()) return Start.PLAIN;
        return takeSafeMode() ? Start.SAFE : Start.NORMAL;
    }

    /** Before the first view of safe mode is built. It is on the disk when this returns. */
    synchronized void safeModeBegins() {
        write(mark, "1");
    }

    /** The first frame of safe mode has been seen. */
    synchronized void safeModeSeen() {
        mark.delete();
    }

    /** The user wants a normal start again, with a new count of crashes. */
    synchronized void tryAgain() {
        times.delete();
        mark.delete();
    }

    /** Whether this start must be in safe mode. Forgets the times, so the start after it is normal again. */
    private boolean takeSafeMode() {
        if (!times.exists()) return false;
        boolean needed = SafeMode.needed(times());
        if (needed) times.delete();
        return needed;
    }

    synchronized String read() {
        return read(log);
    }

    synchronized void clear() {
        log.delete();
    }

    private long[] times() {
        String[] lines = read(times).split("\n");
        long[] out = new long[lines.length];
        int n = 0;
        for (String line : lines) {
            try {
                out[n] = Long.parseLong(line.trim());
                n++;
            } catch (NumberFormatException e) {
                // A damaged line is not a crash time.
            }
        }
        return Arrays.copyOf(out, n);
    }

    private void append(String head, Throwable t) {
        String text = read(log) + "== " + head + ", " + elapsedMs.getAsLong() / 1000 + " s after start of the player\n"
                + trace(t) + "\n";
        if (text.length() > MAX_BYTES) {
            // Keep the newest entries, starting with a whole one.
            int cut = text.indexOf("\n== ", text.length() - MAX_BYTES);
            text = cut < 0 ? text.substring(text.length() - MAX_BYTES) : text.substring(cut + 1);
        }
        write(log, text);
    }

    static String trace(Throwable t) {
        StringBuilder b = new StringBuilder();
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable c = t; c != null && seen.size() < MAX_CAUSES && seen.add(c); c = c.getCause()) {
            String type = c.getClass().getName();
            if (c != t) b.append("caused by ");
            b.append(type);
            if (PLAIN_MESSAGES.contains(type) && c.getMessage() != null) {
                String m = c.getMessage().replace('\n', ' ');
                b.append(": ").append(m, 0, Math.min(m.length(), 300));
            }
            b.append('\n');
            StackTraceElement[] frames = c.getStackTrace();
            for (int i = 0; i < Math.min(frames.length, MAX_FRAMES); i++) {
                b.append("  at ").append(frames[i]).append('\n');
            }
        }
        return b.toString();
    }

    private static String read(File f) {
        if (!f.exists()) return "";
        byte[] buffer = new byte[MAX_BYTES * 2];
        int n = 0;
        try (InputStream in = new FileInputStream(f)) {
            int r;
            while (n < buffer.length && (r = in.read(buffer, n, buffer.length - n)) > 0) n += r;
        } catch (IOException e) {
            return "";
        }
        return new String(buffer, 0, n, StandardCharsets.UTF_8);
    }

    private static void write(File f, String text) {
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (IOException e) {
            // The storage is full or broken; there is nothing better to do here.
        }
    }
}
