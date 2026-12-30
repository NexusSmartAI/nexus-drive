/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/** Date and time of the top bar, always as 2026-01-28 06:48:05. Uses the same memory every second. Free of Android types. */
final class ClockText {
    static final int LENGTH = 19;
    /** The time begins here. */
    static final int TIME = 11;
    /** A little after the change of the second, because the timer of Android may be a moment early. */
    private static final int MARGIN_MS = 4;

    final char[] text = "0000-00-00 00:00:00".toCharArray();
    private final Calendar calendar = new GregorianCalendar();
    private long minute = Long.MIN_VALUE;

    /** @return true when it is another minute than before */
    boolean set(long utcMillis, TimeZone zone) {
        calendar.setTimeZone(zone);
        calendar.setTimeInMillis(utcMillis);
        digits(0, 4, calendar.get(Calendar.YEAR));
        digits(5, 2, calendar.get(Calendar.MONTH) + 1);
        digits(8, 2, calendar.get(Calendar.DAY_OF_MONTH));
        digits(TIME, 2, calendar.get(Calendar.HOUR_OF_DAY));
        digits(TIME + 3, 2, calendar.get(Calendar.MINUTE));
        digits(TIME + 6, 2, calendar.get(Calendar.SECOND));
        long now = Math.floorDiv(utcMillis + zone.getOffset(utcMillis), 60000L);
        boolean changed = now != minute;
        minute = now;
        return changed;
    }

    /** Date, hour and minute, for the spoken text. */
    String spoken() {
        return new String(text, 0, LENGTH - 3);
    }

    /** How long until the next second begins. Asked again each second, so the clock never drifts. */
    static long pause(long utcMillis) {
        return 1000 - Math.floorMod(utcMillis, 1000L) + MARGIN_MS;
    }

    private void digits(int at, int count, int value) {
        for (int i = at + count - 1; i >= at; i--) {
            text[i] = (char) ('0' + value % 10);
            value /= 10;
        }
    }
}
