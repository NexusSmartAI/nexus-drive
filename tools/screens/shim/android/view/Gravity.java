/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.graphics.Rect;

public class Gravity {
    public static final int NO_GRAVITY = 0;
    public static final int TOP = 0x30;
    public static final int BOTTOM = 0x50;
    public static final int LEFT = 3;
    public static final int RIGHT = 5;
    public static final int CENTER_VERTICAL = 0x10;
    public static final int FILL_VERTICAL = 0x70;
    public static final int CENTER_HORIZONTAL = 1;
    public static final int FILL_HORIZONTAL = 7;
    public static final int CENTER = 0x11;
    public static final int FILL = 0x77;
    public static final int START = 0x800003;
    public static final int END = 0x800005;
    public static final int VERTICAL_GRAVITY_MASK = 0x70;
    public static final int HORIZONTAL_GRAVITY_MASK = 7;

    public static void apply(int g, int w, int h, Rect in, Rect out) {
        int x = g & 7;
        int y = g & 0x70;
        if (x == FILL_HORIZONTAL) w = in.width();
        if (y == FILL_VERTICAL) h = in.height();
        int l = x == CENTER_HORIZONTAL ? in.left + (in.width() - w) / 2 : x == RIGHT ? in.right - w : in.left;
        int t = y == CENTER_VERTICAL ? in.top + (in.height() - h) / 2 : y == BOTTOM ? in.bottom - h : in.top;
        out.set(l, t, l + w, t + h);
    }
}
