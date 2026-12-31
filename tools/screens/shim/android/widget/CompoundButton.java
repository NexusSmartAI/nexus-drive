/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;

public abstract class CompoundButton extends Button implements Checkable {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(CompoundButton b, boolean on);
    }

    public CompoundButton(Context c) {
        super(c);
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
    }
}
