/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class BlurMaskFilter extends MaskFilter {
    public enum Blur { NORMAL, SOLID, OUTER, INNER }

    final float sigma;

    public BlurMaskFilter(float radius, Blur style) {
        if (radius <= 0) throw new IllegalArgumentException("radius must be > 0");
        sigma = radius * 0.57735f + 0.5f;
    }
}
