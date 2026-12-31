/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;

/** Android draws it above the app, so it is not on the pictures. The tool only says what it would have said. */
public class Toast {
    public static final int LENGTH_SHORT = 0;
    public static final int LENGTH_LONG = 1;

    private final CharSequence text;

    private Toast(CharSequence text) {
        this.text = text;
    }

    public static Toast makeText(Context c, CharSequence text, int length) {
        return new Toast(text);
    }

    public static Toast makeText(Context c, int text, int length) {
        return new Toast(c.getString(text));
    }

    public void show() {
        System.out.println("Toast: " + text);
    }
}
