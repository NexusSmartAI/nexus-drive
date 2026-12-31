/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Shows the left end. */
public class HorizontalScrollView extends FrameLayout {
    private boolean fill;

    public HorizontalScrollView(Context c) {
        super(c);
    }

    public void setFillViewport(boolean on) {
        fill = on;
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        View v = getChildAt(0);
        int w = 0;
        int h = 0;
        if (v != null) {
            ViewGroup.LayoutParams p = v.getLayoutParams();
            int high = getChildMeasureSpec(hs, 0, p.height);
            v.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), high);
            if (fill && v.getMeasuredWidth() < MeasureSpec.getSize(ws)) v.measure(exact(MeasureSpec.getSize(ws)), high);
            w = v.getMeasuredWidth();
            h = v.getMeasuredHeight();
        }
        setMeasuredDimension(resolveSize(w, ws), resolveSize(h, hs));
    }
}
