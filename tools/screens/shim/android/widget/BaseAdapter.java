/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

public abstract class BaseAdapter implements ListAdapter, SpinnerAdapter {
    /** The one that shows it. */
    AbsListView list;

    public void notifyDataSetChanged() {
        if (list != null) list.requestLayout();
    }

    @Override
    public boolean isEmpty() {
        return getCount() == 0;
    }

    @Override
    public boolean isEnabled(int i) {
        return true;
    }

    @Override
    public boolean areAllItemsEnabled() {
        return true;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }
}
