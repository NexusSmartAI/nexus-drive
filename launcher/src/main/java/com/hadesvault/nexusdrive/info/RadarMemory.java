/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * What the Radar card remembers while it has no connection, so that it does not start the process of Radar again and again
 * only to hear the same, and does not blink. It outlives the card. Main thread only; free of Android types.
 */
final class RadarMemory {
    static final RadarMemory ONE = new RadarMemory();
    private static final long NEVER = -1;

    /** NOT_SET_UP, NOTICE, FILES or STOPPED when that was the last word of Radar, else null. */
    private RadarSign last;
    /** Something may have been set up since the last word. */
    private boolean pagesOpened;
    /** Whether this app could read files when Radar said its last word. */
    private boolean files;
    /** When the card may let a stopped Radar go. */
    private long restAt = NEVER;

    /** The card comes into view. */
    void shown() {
        restAt = NEVER;
    }

    /** Not at each return to home: that would start the process of Radar only to hear the same. */
    boolean mustAsk(boolean mayReadFiles) {
        return !waitsForTheOwner(last) || pagesOpened || mayReadFiles != files;
    }

    /** Only the owner can change that, on the pages of Radar or in his answer to Android. */
    static boolean waitsForTheOwner(RadarSign sign) {
        return sign == RadarSign.NOT_SET_UP || sign == RadarSign.NOTICE || sign == RadarSign.FILES;
    }

    /** The owner has allowed the files since the card asked for them, so Radar starts without another tap. */
    boolean filesCame(boolean mayReadFiles) {
        return last == RadarSign.FILES && mayReadFiles;
    }

    /** With each word of Radar, before heard(). */
    void files(boolean mayReadFiles) {
        files = mayReadFiles;
    }

    /** The message that stays until Radar answers, or null when nothing is known. */
    RadarSign known() {
        return last;
    }

    /** Before the pages of Radar are opened from here. */
    void opensPages() {
        pagesOpened = true;
    }

    /** The user starts Radar. From now on an end of its process is news. */
    void starts() {
        last = null;
        restAt = NEVER;
    }

    /** Android has ended a stopped Radar to get its memory. That is no fault, and there is no reason to start it again. */
    boolean endsQuietly(RadarSign now) {
        return now == RadarSign.ENDED && last == RadarSign.STOPPED;
    }

    void heard(RadarSign now) {
        if (now == RadarSign.CONNECTING || now == RadarSign.ENDED) return;
        last = waitsForTheOwner(now) || now == RadarSign.STOPPED ? now : null;
        pagesOpened = false;
        if (now != RadarSign.STOPPED && now != RadarSign.CLOSED) restAt = NEVER;
    }

    /** How long a stopped Radar keeps its connection. Counts from the first time, also when the connection was lost since. */
    long rest(long now, long most) {
        if (restAt == NEVER) restAt = now + most;
        return Math.max(0, restAt - now);
    }
}
