/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.view.View;

public abstract class AbsListView extends AdapterView<ListAdapter> {
    ListAdapter adapter;

    public static class LayoutParams extends android.view.ViewGroup.LayoutParams {
        public LayoutParams(int w, int h) {
            super(w, h);
        }
    }

    public AbsListView(Context c) {
        super(c);
    }

    @Override
    public ListAdapter getAdapter() {
        return adapter;
    }

    @Override
    public void setAdapter(ListAdapter a) {
        adapter = a;
        if (a instanceof BaseAdapter) ((BaseAdapter) a).list = this;
        requestLayout();
    }

    int columns(int width) {
        return 1;
    }

    int gap() {
        return 0;
    }

    /** Only as many rows as there is room for, from the first one. */
    @Override
    protected void onMeasure(int ws, int hs) {
        super.removeAllViews();
        int w = MeasureSpec.getSize(ws);
        int room = MeasureSpec.getMode(hs) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(hs);
        int inside = w - getPaddingLeft() - getPaddingRight();
        int n = columns(inside);
        int wide = inside / n;
        int y = getPaddingTop();
        for (int i = 0; adapter != null && i < adapter.getCount() && y < room; i += n) {
            int high = 0;
            for (int k = i; k < Math.min(i + n, adapter.getCount()); k++) {
                View v = adapter.getView(k, null, this);
                addView(v);
                android.view.ViewGroup.LayoutParams p = v.getLayoutParams();
                v.measure(FrameLayout.exact(wide), getChildMeasureSpec(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), 0, p.height));
                high = Math.max(high, v.getMeasuredHeight());
            }
            y += high + gap();
        }
        setMeasuredDimension(w, resolveSize(y + getPaddingBottom(), hs));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int inside = r - l - getPaddingLeft() - getPaddingRight();
        int n = columns(inside);
        int y = getPaddingTop();
        int high = 0;
        for (int i = 0; i < getChildCount(); i++) {
            if (i > 0 && i % n == 0) {
                y += high + gap();
                high = 0;
            }
            View v = getChildAt(i);
            int x = getPaddingLeft() + i % n * (inside / n);
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
            high = Math.max(high, v.getMeasuredHeight());
        }
    }
}
