/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;

public class ListView extends AbsListView {
    private int divider;

    public ListView(Context c) {
        super(c);
    }

    public void setDividerHeight(int h) {
        divider = h;
        requestLayout();
    }

    @Override
    int gap() {
        return divider;
    }
}
