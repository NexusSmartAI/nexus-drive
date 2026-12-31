/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;

public class BitmapDrawable extends Drawable {
    private final Bitmap b;

    public BitmapDrawable(Resources r, Bitmap b) {
        this.b = b;
    }

    public final Bitmap getBitmap() {
        return b;
    }

    @Override
    public int getIntrinsicWidth() {
        return b.getWidth();
    }

    @Override
    public int getIntrinsicHeight() {
        return b.getHeight();
    }

    @Override
    public void draw(Canvas c) {
        Paint p = new Paint();
        p.setColorFilter(filter);
        c.drawBitmap(b, null, getBounds(), p);
    }

    @Override
    public void setAlpha(int a) {
    }

    @Override
    public void setColorFilter(ColorFilter f) {
        filter = f;
    }

    @Override
    public int getOpacity() {
        return -3;
    }
}
