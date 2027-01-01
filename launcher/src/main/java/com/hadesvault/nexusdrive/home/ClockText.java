/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Time and date of the top bar, always as 18:12 and 2027-01-01, Friday. Uses the same memory until a new day. Free of Android types. */
final class ClockText {
    static final int LENGTH = 5;
    /** A little after the change of the second, because the timer of Android may be a moment early. */
    private static final int MARGIN_MS = 4;

    final char[] text = "00:00".toCharArray();
    /** In English, as all words of the app. */
    String date = "";
    /** The date without the name of the day. */
    String shortDate = "";
    private final Calendar calendar = new GregorianCalendar();
    private long minute = Long.MIN_VALUE;
    private long day = Long.MIN_VALUE;

    /** @return true when it is another minute than before */
    boolean set(long utcMillis, TimeZone zone) {
        long now = Math.floorDiv(utcMillis + zone.getOffset(utcMillis), 60000L);
        if (now == minute) return false;
        minute = now;
        calendar.setTimeZone(zone);
        calendar.setTimeInMillis(utcMillis);
        digits(0, calendar.get(Calendar.HOUR_OF_DAY));
        digits(3, calendar.get(Calendar.MINUTE));
        long today = Math.floorDiv(now, 24 * 60L);
        if (today != day) {
            day = today;
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd, EEEE", Locale.ENGLISH);
            format.setTimeZone(zone);
            date = format.format(new Date(utcMillis));
            shortDate = date.substring(0, date.indexOf(','));
        }
        return true;
    }

    String spoken() {
        return new String(text) + ", " + date;
    }

    /** How long until the next second begins. Asked again each second, so the clock never drifts. */
    static long pause(long utcMillis) {
        return 1000 - Math.floorMod(utcMillis, 1000L) + MARGIN_MS;
    }

    private void digits(int at, int value) {
        text[at] = (char) ('0' + value / 10);
        text[at + 1] = (char) ('0' + value % 10);
    }
}
