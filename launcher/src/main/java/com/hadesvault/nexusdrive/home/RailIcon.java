/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.ImageView;

import com.hadesvault.nexusdrive.core.Ui;

/**
 * The icon of an app in the rail. A square one gets round corners, an edge of light and a shadow, so that it looks as raised
 * as the rest; one with its own shape stays as it is.
 */
@SuppressLint("AppCompatCustomView")
final class RailIcon extends ImageView {
    private static final float CORNER = 0.235f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    /** The picture when it is square, else null. */
    private Bitmap square;

    RailIcon(Context c) {
        super(c);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Ui.dp(c, 1));
        shade.setColor(0x24000000);
    }

    @Override
    public void setImageResource(int res) {
        square = null;
        super.setImageResource(res);
    }

    @Override
    public void setImageBitmap(Bitmap b) {
        square = b != null && full(b) ? b : null;
        super.setImageBitmap(b);
        arrange();
    }

    /** Nothing can be seen through at the corners. */
    private static boolean full(Bitmap b) {
        int right = b.getWidth() - 1;
        int low = b.getHeight() - 1;
        return right == low && right > 0 && b.getPixel(0, 0) >>> 24 == 255 && b.getPixel(right, 0) >>> 24 == 255
                && b.getPixel(0, low) >>> 24 == 255 && b.getPixel(right, low) >>> 24 == 255;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        arrange();
    }

    private void arrange() {
        if (square == null || getWidth() == 0) return;
        int w = getWidth() - getPaddingLeft() - getPaddingRight();
        int h = getHeight() - getPaddingTop() - getPaddingBottom();
        float size = Math.min(w, h);
        float left = getPaddingLeft() + (w - size) / 2;
        float top = getPaddingTop() + (h - size) / 2;
        box.set(left, top, left + size, top + size);
        BitmapShader picture = new BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix fit = new Matrix();
        fit.setScale(size / square.getWidth(), size / square.getHeight());
        fit.postTranslate(left, top);
        picture.setLocalMatrix(fit);
        paint.setShader(picture);
        edge.setShader(new LinearGradient(0, top, 0, top + size, new int[]{0x73FFFFFF, 0x14FFFFFF, 0x0DFFFFFF},
                new float[]{0, 0.4f, 1}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (square == null) {
            super.onDraw(canvas);
            return;
        }
        float dp = edge.getStrokeWidth();
        float r = box.width() * CORNER;
        // Four plain areas look like a soft shadow and cost less than a blurred one.
        for (int i = 0; i < 4; i++) {
            float out = (4 - 2 * i) * dp;
            canvas.drawRoundRect(box.left - out, box.top - out + 2.7f * dp, box.right + out, box.bottom + out + 2.7f * dp,
                    r + out, r + out, shade);
        }
        canvas.drawRoundRect(box, r, r, paint);
        float in = dp / 2;
        canvas.drawRoundRect(box.left + in, box.top + in, box.right - in, box.bottom - in, r - in, r - in, edge);
    }
}
