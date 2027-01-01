/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;

public class GridView extends AbsListView {
    private int columns = 1;
    private int width;
    private int gap;

    public GridView(Context c) {
        super(c);
    }

    public void setNumColumns(int n) {
        columns = n;
        requestLayout();
    }

    public void setColumnWidth(int w) {
        width = w;
        requestLayout();
    }

    public void setVerticalSpacing(int g) {
        gap = g;
        requestLayout();
    }

    @Override
    int gap() {
        return gap;
    }

    @Override
    int columns(int inside) {
        return columns > 0 ? columns : Math.max(1, width == 0 ? 2 : inside / width);
    }
}
