/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * What the server said about a file whose download has begun. Only when it still says the same may the download go on
 * where it stopped; otherwise two different files would be put together. Free of Android.
 */
final class PartMark {
    /** Date or tag of the file; what goes into If-Range. */
    final String version;
    final long total;

    PartMark(String version, long total) {
        this.version = version;
        this.total = total;
    }

    /** The date first: mirrors of a server give the same date for a file, but often not the same tag. */
    static PartMark of(String modified, String etag, long total) {
        String v = clean(modified);
        if (v.isEmpty() && !clean(etag).startsWith("W/")) v = clean(etag);
        return v.isEmpty() || total <= 0 ? null : new PartMark(v, total);
    }

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\p{Cntrl}", "").trim();
    }

    String text() {
        return version + "\n" + total + "\n";
    }

    /** @return null when the text is missing or damaged */
    static PartMark parse(String text) {
        String[] l = text.split("\n", -1);
        if (l.length != 3 || l[0].isEmpty()) return null;
        try {
            long total = Long.parseLong(l[1]);
            return total > 0 ? new PartMark(l[0], total) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Where to go on: a little before the end, because the last piece may not have reached the memory with the power. */
    long from(long have) {
        long back = 256 * 1024;
        if (have <= back || have > total) return 0;
        return (have - back) / 4096 * 4096;
    }

    /** Whether "Content-Range: bytes 100-199/200" is the rest of the same file from this place on. */
    boolean continues(String range, long from) {
        return range != null && range.trim().equals("bytes " + from + "-" + (total - 1) + "/" + total);
    }

    /** The whole size in such a header, or -1. */
    static long totalOf(String range) {
        int cut = range == null ? -1 : range.lastIndexOf('/');
        if (cut < 0) return -1;
        try {
            return Long.parseLong(range.substring(cut + 1).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
