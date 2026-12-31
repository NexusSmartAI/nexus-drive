/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.util;

public class DisplayMetrics {
    public int widthPixels = screens.Stage.width;
    public int heightPixels = screens.Stage.height;
    public float density = screens.Stage.density;
    public float scaledDensity = screens.Stage.density;
    public int densityDpi = Math.round(160 * screens.Stage.density);
    public float xdpi = densityDpi;
    public float ydpi = densityDpi;
}
