/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

public class InsetDrawable extends LayerDrawable {
    public InsetDrawable(Drawable d, int l, int t, int r, int b) {
        super(new Drawable[]{d});
        setLayerInset(0, l, t, r, b);
    }

    public InsetDrawable(Drawable d, int in) {
        this(d, in, in, in, in);
    }

    public Drawable getDrawable() {
        return getDrawable(0);
    }
}
