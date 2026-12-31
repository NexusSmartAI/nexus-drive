/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.text.format;

import android.content.Context;

import java.util.Locale;

public class DateFormat {
    public static boolean is24HourFormat(Context c) {
        return true;
    }

    public static String getBestDateTimePattern(Locale l, String s) {
        return s.replace("EEEE", "EEEE ").replace("MMMM", " MMMM").replace("EEE", s.contains("EEEE") ? "EEE" : "EEE ").trim();
    }
}
