/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import com.hadesvault.nexusdrive.core.Palette;

/**
 * The lit part of a ring, for a view that draws above the picture of the screen. Lighter at its upper end, wherever that is.
 * Drawing allocates nothing. Angles in degrees, 0 is up, clockwise.
 */
public final class LitArc {
    /** A known value is never invisible. */
    private static final float LEAST = 3;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF circle = new RectF();
    /** From 0 to 1; the matrix lays it over the arc. */
    private final Shader light;
    private final Matrix over = new Matrix();
    private final int unlit;
    private float radius;
    private float width;
    private float from;
    private float range;
    private float part = Float.NaN;
    private boolean dim;

    public LitArc(Palette p) {
        light = new LinearGradient(0, 0, 0, 1, p.lit0, p.lit1, Shader.TileMode.CLAMP);
        unlit = p.unlit;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    /** @param range how far it goes for the whole scale */
    public void place(float x, float y, float radius, float width, float from, float range) {
        circle.set(x - radius, y - radius, x + radius, y + radius);
        this.radius = radius;
        this.width = width;
        this.from = from;
        this.range = range;
        light();
    }

    /**
     * @param part share of the scale, 0 to 1; NaN for no light
     * @return whether this can be seen: a step of less than one pixel is left out
     */
    public boolean set(float part) {
        float next = Float.isNaN(part) ? part : Math.max(0, Math.min(1, part));
        if (Float.isNaN(next) && Float.isNaN(this.part)) return false;
        if (radius > 0 && Math.abs(next - this.part) * Math.toRadians(range) * radius < 1) return false;
        this.part = next;
        light();
        return true;
    }

    /** Steps back while something more important is lit on the same ring. */
    public void dim(boolean on) {
        dim = on;
        light();
    }

    private float sweep() {
        return Math.max(LEAST, range * part);
    }

    private void light() {
        paint.setStrokeWidth(dim ? width * 0.9f : width);
        paint.setColor(dim ? unlit : 0xFF000000);
        paint.setShader(dim ? null : light);
        if (dim || radius <= 0 || Float.isNaN(part)) return;
        float to = from + sweep();
        float high = Math.max(-cos(from), -cos(to));
        float low = Math.min(-cos(from), -cos(to));
        if (from <= 0 && to >= 0 || to >= 360) low = -1;
        if (from <= -180 || to >= 180) high = 1;
        over.setScale(1, Math.max(1, (high - low) * radius));
        over.postTranslate(0, circle.centerY() + low * radius);
        light.setLocalMatrix(over);
        // A paint looks at the matrix only when it gets the shader.
        paint.setShader(null);
        paint.setShader(light);
    }

    private static float cos(float degrees) {
        return (float) Math.cos(Math.toRadians(degrees));
    }

    public void draw(Canvas c) {
        if (!Float.isNaN(part)) c.drawArc(circle, from - 90, sweep(), false, paint);
    }
}
