/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class DashPathEffect extends PathEffect {
    final float[] on;

    public DashPathEffect(float[] on, float phase) {
        this.on = on;
    }
}
