/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;

public abstract class Drawable {
    public interface Callback {
        void invalidateDrawable(Drawable who);

        void scheduleDrawable(Drawable who, Runnable what, long when);

        void unscheduleDrawable(Drawable who, Runnable what);
    }

    public abstract static class ConstantState {
        public abstract Drawable newDrawable();

        public abstract int getChangingConfigurations();
    }

    private final Rect bounds = new Rect();
    protected ColorFilter filter;
    private int[] state = {};
    private int level;

    public abstract void draw(Canvas c);

    public abstract void setAlpha(int a);

    public abstract void setColorFilter(ColorFilter f);

    public abstract int getOpacity();

    public void setBounds(int l, int t, int r, int b) {
        bounds.set(l, t, r, b);
        onBoundsChange(bounds);
    }

    public void setBounds(Rect r) {
        setBounds(r.left, r.top, r.right, r.bottom);
    }

    protected void onBoundsChange(Rect r) {
    }

    public final Rect getBounds() {
        return bounds;
    }

    public final Rect copyBounds() {
        return new Rect(bounds);
    }

    public int getIntrinsicWidth() {
        return -1;
    }

    public int getIntrinsicHeight() {
        return -1;
    }

    public int getMinimumWidth() {
        return Math.max(0, getIntrinsicWidth());
    }

    public int getMinimumHeight() {
        return Math.max(0, getIntrinsicHeight());
    }

    public boolean getPadding(Rect r) {
        r.set(0, 0, 0, 0);
        return false;
    }

    public Drawable mutate() {
        return this;
    }

    public void setTint(int c) {
        filter = new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN);
    }

    public void setTintList(ColorStateList c) {
        if (c == null) filter = null;
        else setTint(c.getDefaultColor());
    }

    public boolean setState(int[] s) {
        state = s;
        return onStateChange(s);
    }

    public int[] getState() {
        return state;
    }

    protected boolean onStateChange(int[] s) {
        return false;
    }

    public boolean isStateful() {
        return false;
    }

    public final boolean setLevel(int l) {
        level = l;
        return onLevelChange(l);
    }

    public final int getLevel() {
        return level;
    }

    protected boolean onLevelChange(int l) {
        return false;
    }

    public boolean setVisible(boolean on, boolean restart) {
        return false;
    }

    public void invalidateSelf() {
    }

    public ConstantState getConstantState() {
        return null;
    }
}
