/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.Locale;

/** Limits for getting a map file, free of Android. */
final class TransferRules {
    static final long MB = 1024 * 1024;
    static final long MAX_BYTES = 2048 * MB;
    /** The player itself needs some free space to work. */
    static final long RESERVE = 100 * MB;
    /** What the app loads by itself must never be the reason for a full player. */
    static final long AUTO_RESERVE = 1024 * MB;
    /** A larger map is loaded only when the user says so: the internet comes from a phone. */
    static final long AUTO_BYTES = 1200 * MB;

    private TransferRules() {
    }

    /** @return null when it may start, otherwise the reason as a fixed code */
    static String refuse(long size, long free, long reserve) {
        if (size <= 0) return "no_size";
        if (size > MAX_BYTES) return "too_large";
        return free - size < reserve ? "no_space" : null;
    }

    /** Whole percent, or -1 when the size is unknown. */
    static int percent(long done, long total) {
        if (total <= 0 || done < 0) return -1;
        return (int) Math.min(100, done * 100.0 / total);
    }

    static String megabytes(long bytes) {
        return String.format(Locale.ROOT, "%d", (bytes + MB - 1) / MB);
    }
}
