/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** The front of a tile or a key outside the baked picture. Its edge is light at the top, as Material.edge() draws it. */
final class Face extends Drawable {
    static final float TILE = 1;
    static final float KEY = 1.15f;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int top;
    private final int bottom;
    private final float radius;
    private final float dp;
    private final float strength;

    /** @param radius and dp in pixels */
    Face(int top, int bottom, float radius, float dp, float strength) {
        this.top = top;
        this.bottom = bottom;
        this.radius = radius;
        this.dp = dp;
        this.strength = strength;
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(dp);
    }

    @Override
    protected void onBoundsChange(Rect b) {
        if (b.height() <= 0) return;
        fill.setShader(new LinearGradient(0, b.top, 0, b.bottom, top, bottom, Shader.TileMode.CLAMP));
        edge.setShader(new LinearGradient(0, b.top, 0, b.bottom, new int[]{white(0.2f), white(0.075f), white(0.0525f)},
                new float[]{0, Math.min(0.4f, 22 * dp / b.height()), 1}, Shader.TileMode.CLAMP));
    }

    private int white(float share) {
        return Palette.alpha(0xFFFFFFFF, Math.round(255 * share * strength));
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        c.drawRoundRect(b.left, b.top, b.right, b.bottom, radius, radius, fill);
        float in = dp / 2;
        c.drawRoundRect(b.left + in, b.top + in, b.right - in, b.bottom - in, radius - in, radius - in, edge);
    }

    @Override
    public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
        edge.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        fill.setColorFilter(filter);
        edge.setColorFilter(filter);
    }

    @SuppressWarnings("deprecation") // Has to be there until Android 10.
    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
