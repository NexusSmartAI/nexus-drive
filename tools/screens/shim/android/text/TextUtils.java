/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.text;

import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class TextUtils {
    public enum TruncateAt { START, MIDDLE, END, MARQUEE }

    public static boolean isEmpty(CharSequence s) {
        return s == null || s.length() == 0;
    }

    public static boolean equals(CharSequence a, CharSequence b) {
        return a == null ? b == null : b != null && a.toString().contentEquals(b);
    }

    public static String join(CharSequence between, Iterable<?> all) {
        return StreamSupport.stream(all.spliterator(), false).map(String::valueOf).collect(Collectors.joining(between));
    }

    public static String join(CharSequence between, Object[] all) {
        return join(between, java.util.Arrays.asList(all));
    }

    public static CharSequence ellipsize(CharSequence s, TextPaint p, float width, TruncateAt where) {
        return android.widget.TextView.split(s.toString(), p, width, 1, true).get(0);
    }
}
