/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

public class LinearLayout extends ViewGroup {
    public static final int HORIZONTAL = 0;
    public static final int VERTICAL = 1;

    public static class LayoutParams extends MarginLayoutParams {
        public float weight;
        public int gravity = -1;

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, float weight) {
            super(w, h);
            this.weight = weight;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }
    }

    private int orientation;
    private int gravity = Gravity.TOP | Gravity.LEFT;
    private int used;

    public LinearLayout(Context c) {
        super(c);
    }

    public LinearLayout(Context c, AttributeSet a) {
        super(c);
    }

    public void setOrientation(int o) {
        orientation = o;
        requestLayout();
    }

    public int getOrientation() {
        return orientation;
    }

    public void setGravity(int g) {
        gravity = g;
        requestLayout();
    }

    public int getGravity() {
        return gravity;
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(orientation == VERTICAL ? -1 : -2, -2);
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    private int along(View v) {
        return orientation == VERTICAL ? v.getMeasuredHeight() : v.getMeasuredWidth();
    }

    private int margins(LayoutParams p) {
        return orientation == VERTICAL ? p.topMargin + p.bottomMargin : p.leftMargin + p.rightMargin;
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        boolean down = orientation == VERTICAL;
        int main = down ? hs : ws;
        int side = down ? getPaddingTop() + getPaddingBottom() : getPaddingLeft() + getPaddingRight();
        boolean exact = MeasureSpec.getMode(main) == MeasureSpec.EXACTLY;
        float weights = 0;
        used = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            weights += p.weight;
            used += margins(p);
            if (p.weight > 0 && (down ? p.height : p.width) == 0 && exact) continue;
            int size = down ? p.height : p.width;
            if (p.weight > 0 && size == 0) {
                if (down) p.height = -2;
                else p.width = -2;
            }
            int taken = weights == 0 || p.weight == 0 ? used - margins(p) : 0;
            measureChildWithMargins(v, ws, down ? 0 : taken, hs, down ? taken : 0);
            if (down) p.height = size;
            else p.width = size;
            used += along(v);
        }
        int most = MeasureSpec.getMode(main) == MeasureSpec.UNSPECIFIED ? used : MeasureSpec.getSize(main) - side;
        int whole = exact ? most : Math.min(most, used);
        int rest = (exact || weights > 0 ? most : whole) - used;
        if (weights > 0 && rest != 0) {
            for (int i = 0; i < getChildCount(); i++) {
                View v = getChildAt(i);
                if (v.getVisibility() == GONE) continue;
                LayoutParams p = (LayoutParams) v.getLayoutParams();
                if (p.weight <= 0) continue;
                int extra = Math.round(rest * p.weight / weights);
                rest -= extra;
                weights -= p.weight;
                boolean fresh = (down ? p.height : p.width) == 0 && exact;
                int size = FrameLayout.exact((fresh ? 0 : along(v)) + extra);
                if (down) v.measure(getChildMeasureSpec(ws, getPaddingLeft() + getPaddingRight() + p.leftMargin + p.rightMargin, p.width), size);
                else v.measure(size, getChildMeasureSpec(hs, getPaddingTop() + getPaddingBottom() + p.topMargin + p.bottomMargin, p.height));
            }
        }
        used = 0;
        int across = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            used += along(v) + margins(p);
            across = Math.max(across, down ? v.getMeasuredWidth() + p.leftMargin + p.rightMargin : v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        int w = (down ? across : used) + getPaddingLeft() + getPaddingRight();
        int h = (down ? used : across) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(Math.max(w, getSuggestedMinimumWidth()), ws),
                resolveSize(Math.max(h, getSuggestedMinimumHeight()), hs));
        // What fills the other direction, when its size was not known before.
        int other = down ? ws : hs;
        if (MeasureSpec.getMode(other) == MeasureSpec.EXACTLY) return;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            if (v.getVisibility() == GONE || (down ? p.width : p.height) != -1) continue;
            if (down) v.measure(FrameLayout.exact(getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - p.leftMargin - p.rightMargin), FrameLayout.exact(v.getMeasuredHeight()));
            else v.measure(FrameLayout.exact(v.getMeasuredWidth()), FrameLayout.exact(getMeasuredHeight() - getPaddingTop() - getPaddingBottom() - p.topMargin - p.bottomMargin));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        boolean down = orientation == VERTICAL;
        int w = r - l - getPaddingLeft() - getPaddingRight();
        int h = b - t - getPaddingTop() - getPaddingBottom();
        int at;
        if (down) {
            int g = gravity & Gravity.VERTICAL_GRAVITY_MASK;
            at = getPaddingTop() + (g == Gravity.CENTER_VERTICAL ? (h - used) / 2 : g == Gravity.BOTTOM ? h - used : 0);
        } else {
            int g = gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            at = getPaddingLeft() + (g == Gravity.CENTER_HORIZONTAL ? (w - used) / 2 : g == Gravity.RIGHT ? w - used : 0);
        }
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            int g = p.gravity == -1 ? gravity : p.gravity;
            int x;
            int y;
            if (down) {
                at += p.topMargin;
                y = at;
                g &= Gravity.HORIZONTAL_GRAVITY_MASK;
                x = getPaddingLeft() + (g == Gravity.CENTER_HORIZONTAL ? (w - v.getMeasuredWidth()) / 2 + p.leftMargin - p.rightMargin
                        : g == Gravity.RIGHT ? w - v.getMeasuredWidth() - p.rightMargin : p.leftMargin);
                at += v.getMeasuredHeight() + p.bottomMargin;
            } else {
                at += p.leftMargin;
                x = at;
                g &= Gravity.VERTICAL_GRAVITY_MASK;
                y = getPaddingTop() + (g == Gravity.CENTER_VERTICAL ? (h - v.getMeasuredHeight()) / 2 + p.topMargin - p.bottomMargin
                        : g == Gravity.BOTTOM ? h - v.getMeasuredHeight() - p.bottomMargin : p.topMargin);
                at += v.getMeasuredWidth() + p.rightMargin;
            }
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }
}
