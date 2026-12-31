/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

public class FrameLayout extends ViewGroup {
    public static class LayoutParams extends MarginLayoutParams {
        public int gravity = -1;

        public LayoutParams(int w, int h) {
            super(w, h);
        }

        public LayoutParams(int w, int h, int gravity) {
            super(w, h);
            this.gravity = gravity;
        }

        public LayoutParams(ViewGroup.LayoutParams p) {
            super(p);
        }
    }

    public FrameLayout(Context c) {
        super(c);
    }

    public FrameLayout(Context c, AttributeSet a) {
        super(c);
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(-1, -1);
    }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int w = 0;
        int h = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            measureChildWithMargins(v, ws, 0, hs, 0);
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            w = Math.max(w, v.getMeasuredWidth() + p.leftMargin + p.rightMargin);
            h = Math.max(h, v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        w = Math.max(getSuggestedMinimumWidth(), w + getPaddingLeft() + getPaddingRight());
        h = Math.max(getSuggestedMinimumHeight(), h + getPaddingTop() + getPaddingBottom());
        setMeasuredDimension(resolveSize(w, ws), resolveSize(h, hs));
        // Children that fill a frame of unknown size are measured again.
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            ViewGroup.LayoutParams p = v.getLayoutParams();
            if (v.getVisibility() == GONE || p.width != -1 && p.height != -1) continue;
            measureChildWithMargins(v, p.width == -1 ? exact(getMeasuredWidth()) : ws, 0, p.height == -1 ? exact(getMeasuredHeight()) : hs, 0);
        }
    }

    static int exact(int size) {
        return MeasureSpec.makeMeasureSpec(Math.max(0, size), MeasureSpec.EXACTLY);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (v.getVisibility() == GONE) continue;
            LayoutParams p = (LayoutParams) v.getLayoutParams();
            Rect out = new Rect();
            Gravity.apply(p.gravity == -1 ? Gravity.TOP | Gravity.LEFT : p.gravity, v.getMeasuredWidth(), v.getMeasuredHeight(),
                    new Rect(getPaddingLeft() + p.leftMargin, getPaddingTop() + p.topMargin, r - l - getPaddingRight() - p.rightMargin,
                            b - t - getPaddingBottom() - p.bottomMargin), out);
            v.layout(out.left, out.top, out.right, out.bottom);
        }
    }
}
