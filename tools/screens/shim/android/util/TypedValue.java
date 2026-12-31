/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.util;

public class TypedValue {
    public static final int COMPLEX_UNIT_PX = 0;
    public static final int COMPLEX_UNIT_DIP = 1;
    public static final int COMPLEX_UNIT_SP = 2;
    public int type;
    public int data;
    public int resourceId;

    public static float applyDimension(int unit, float v, DisplayMetrics m) {
        return unit == COMPLEX_UNIT_PX ? v : v * m.density;
    }
}
