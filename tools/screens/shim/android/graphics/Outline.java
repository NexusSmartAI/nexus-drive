/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public final class Outline {
    public final RectF box = new RectF();
    public float radius;
    public boolean set;

    public void setRoundRect(int l, int t, int r, int b, float radius) {
        box.set(l, t, r, b);
        this.radius = radius;
        set = true;
    }

    public void setRoundRect(Rect r, float radius) {
        setRoundRect(r.left, r.top, r.right, r.bottom, radius);
    }

    public void setRect(int l, int t, int r, int b) {
        setRoundRect(l, t, r, b, 0);
    }

    public void setOval(int l, int t, int r, int b) {
        setRoundRect(l, t, r, b, Math.min(r - l, b - t) / 2f);
    }
}
