/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * Pieces of the online map on the disk, one file for each. They are used for at least 7 days without asking the
 * server again, and also after that while there is no internet. When the folder is full, the oldest go first.
 * Any background thread.
 */
final class TileDisk {
    static final long DAY_MS = 24 * 3600_000L;
    static final long LEAST_KEEP_MS = 7 * DAY_MS;
    private static final long MOST_KEEP_MS = 365 * DAY_MS;
    /** Larger pictures are not kept and not used. */
    static final int MAX_IMAGE = 256 * 1024;
    private static final int MAGIC = 0x4E44_5431;
    private static final int MAX_MARK = 1000;
    private static final String END = ".tile";
    private static final String PART = ".part";

    static final class Saved {
        final byte[] image;
        /** When the server gave or confirmed it, by the clock of the player. */
        final long loaded;
        /** Until then the server need not be asked. */
        final long due;
        final String etag;
        final String modified;

        Saved(byte[] image, long loaded, long due, String etag, String modified) {
            this.image = image;
            this.loaded = loaded;
            this.due = due;
            this.etag = etag;
            this.modified = modified;
        }
    }

    private final File folder;
    private final long limit;
    /** -1 until the folder has been counted. */
    private long bytes = -1;

    TileDisk(File folder, long limit) {
        this.folder = folder;
        this.limit = limit;
    }

    /** What is saved has to be asked for again: it is old, or the clock of the player was wrong. */
    static boolean old(long loaded, long due, long now) {
        return now >= due || now < loaded - DAY_MS;
    }

    static long due(long now, long keepMs) {
        return now + Math.max(LEAST_KEEP_MS, Math.min(MOST_KEEP_MS, keepMs));
    }

    /** Null when there is none. A damaged file is removed. */
    synchronized Saved read(long key) {
        File f = file(key, END);
        if (!f.isFile()) return null;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
            if (in.readInt() != MAGIC) throw new IOException("mark");
            long loaded = in.readLong();
            long due = in.readLong();
            String etag = in.readUTF();
            String modified = in.readUTF();
            int length = in.readInt();
            if (length <= 0 || length > MAX_IMAGE) throw new IOException("length");
            byte[] image = new byte[length];
            in.readFully(image);
            return new Saved(image, loaded, due, etag, modified);
        } catch (IOException e) {
            remove(key);
            return null;
        }
    }

    synchronized void write(long key, Saved s) throws IOException {
        if (s.image.length == 0 || s.image.length > MAX_IMAGE) throw new IOException("length");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("no folder");
        count();
        File part = file(key, PART);
        File end = file(key, END);
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(part)))) {
            out.writeInt(MAGIC);
            out.writeLong(s.loaded);
            out.writeLong(s.due);
            out.writeUTF(mark(s.etag));
            out.writeUTF(mark(s.modified));
            out.writeInt(s.image.length);
            out.write(s.image);
        } catch (IOException e) {
            part.delete();
            throw e;
        }
        bytes -= end.length();
        if (!part.renameTo(end)) {
            // Some systems do not replace an existing file.
            end.delete();
            if (!part.renameTo(end)) {
                part.delete();
                bytes = -1;
                throw new IOException("rename");
            }
        }
        bytes += end.length();
        if (bytes > limit) trim();
    }

    synchronized void remove(long key) {
        File f = file(key, END);
        long size = f.length();
        if (f.delete() && bytes >= 0) bytes -= size;
    }

    synchronized long bytes() {
        count();
        return bytes;
    }

    synchronized void clear() {
        File[] all = folder.listFiles();
        if (all != null) for (File f : all) f.delete();
        bytes = -1;
    }

    private void count() {
        if (bytes >= 0) return;
        bytes = 0;
        File[] all = folder.listFiles();
        if (all == null) return;
        for (File f : all) {
            if (f.getName().endsWith(PART)) f.delete();
            else bytes += f.length();
        }
    }

    /** Makes some room at once, so that this does not run after every new piece. */
    private void trim() {
        File[] all = folder.listFiles();
        if (all == null) return;
        long[][] age = new long[all.length][];
        for (int i = 0; i < all.length; i++) age[i] = new long[]{all[i].lastModified(), i, all[i].length()};
        Arrays.sort(age, (a, b) -> a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]));
        long goal = limit / 10 * 9;
        for (long[] a : age) {
            if (bytes <= goal) return;
            if (all[(int) a[1]].delete()) bytes -= a[2];
        }
    }

    /** A mark that is too long is left out; the piece is then loaded completely next time. */
    private static String mark(String s) {
        return s.length() > MAX_MARK ? "" : s;
    }

    private File file(long key, String end) {
        return new File(folder, TileKey.zoom(key) + "_" + TileKey.x(key) + "_" + TileKey.y(key) + end);
    }
}
