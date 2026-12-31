/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Under a finger the whole area has the colour of the ripple, as Android shows it at its end. */
public class RippleDrawable extends LayerDrawable {
    private final Drawable mask;
    private int color;

    public RippleDrawable(ColorStateList color, Drawable content, Drawable mask) {
        super(new Drawable[]{content});
        this.mask = mask;
        this.color = color.getDefaultColor();
    }

    public void setColor(ColorStateList c) {
        color = c.getDefaultColor();
    }

    @Override
    public void draw(Canvas c) {
        super.draw(c);
        boolean pressed = false;
        for (int s : getState()) pressed |= s == android.R.attr.state_pressed;
        Drawable area = mask != null ? mask : getDrawable(0);
        if (!pressed || area == null) return;
        area.setBounds(getBounds());
        Paint p = new Paint();
        p.setAlpha(color >>> 24);
        p.setColorFilter(new android.graphics.PorterDuffColorFilter(color | 0xFF000000, android.graphics.PorterDuff.Mode.SRC_IN));
        c.saveLayer(null, p);
        area.draw(c);
        c.restore();
    }
}
