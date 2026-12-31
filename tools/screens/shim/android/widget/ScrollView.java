/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Shows the upper end. */
public class ScrollView extends FrameLayout {
    private boolean fill;

    public ScrollView(Context c) {
        super(c);
    }

    public ScrollView(Context c, AttributeSet a) {
        super(c);
    }

    public void setFillViewport(boolean on) {
        fill = on;
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        View v = getChildAt(0);
        int h = getPaddingTop() + getPaddingBottom();
        int w = getPaddingLeft() + getPaddingRight();
        if (v != null && v.getVisibility() != GONE) {
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            int wide = getChildMeasureSpec(ws, w + p.leftMargin + p.rightMargin, p.width);
            v.measure(wide, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int room = MeasureSpec.getSize(hs) - h;
            if (fill && MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY && v.getMeasuredHeight() < room) v.measure(wide, exact(room));
            h += v.getMeasuredHeight();
            w += v.getMeasuredWidth();
        }
        setMeasuredDimension(resolveSize(w, ws), resolveSize(h, hs));
    }
}
