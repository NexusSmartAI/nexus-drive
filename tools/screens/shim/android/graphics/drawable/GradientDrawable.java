/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

public class GradientDrawable extends Drawable {
    public static final int RECTANGLE = 0;
    public static final int OVAL = 1;
    public static final int LINE = 2;
    public static final int RING = 3;

    public enum Orientation { TOP_BOTTOM, TR_BL, RIGHT_LEFT, BR_TL, BOTTOM_TOP, BL_TR, LEFT_RIGHT, TL_BR }

    private Orientation way = Orientation.TOP_BOTTOM;
    private int[] colors = {0, 0};
    private float radius;
    private float[] radii;
    private int shape;
    private int stroke;
    private int strokeColor;
    private float dash;
    private float dashGap;
    private int width = -1;
    private int height = -1;
    private int alpha = 255;

    public GradientDrawable() {
    }

    public GradientDrawable(Orientation way, int[] colors) {
        this.way = way;
        this.colors = colors;
    }

    public void setOrientation(Orientation o) {
        way = o;
    }

    public void setColor(int c) {
        colors = new int[]{c, c};
    }

    public void setColor(ColorStateList c) {
        setColor(c.getDefaultColor());
    }

    public void setColors(int[] c) {
        colors = c;
    }

    public void setCornerRadius(float r) {
        radius = r;
    }

    public void setCornerRadii(float[] r) {
        radii = r;
    }

    public void setShape(int s) {
        shape = s;
    }

    public void setStroke(int w, int c) {
        stroke = w;
        strokeColor = c;
    }

    public void setStroke(int w, int c, float dash, float gap) {
        setStroke(w, c);
        this.dash = dash;
        dashGap = gap;
    }

    public void setSize(int w, int h) {
        width = w;
        height = h;
    }

    @Override
    public int getIntrinsicWidth() {
        return width;
    }

    @Override
    public int getIntrinsicHeight() {
        return height;
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float in = stroke / 2f;
        RectF r = new RectF(b.left + in, b.top + in, b.right - in, b.bottom - in);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setAlpha(alpha);
        boolean across = way == Orientation.LEFT_RIGHT;
        if (colors[0] == colors[colors.length - 1]) p.setColor(colors[0]);
        else p.setShader(new LinearGradient(r.left, r.top, across ? r.right : r.left, across ? r.top : r.bottom, colors, null, Shader.TileMode.CLAMP));
        shape(c, r, p);
        if (stroke == 0) return;
        p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(stroke);
        p.setColor(strokeColor);
        if (dash > 0) p.setPathEffect(new DashPathEffect(new float[]{dash, dashGap}, 0));
        shape(c, r, p);
    }

    private void shape(Canvas c, RectF r, Paint p) {
        if (shape == OVAL) {
            c.drawOval(r, p);
        } else if (radii != null) {
            Path way = new Path();
            way.addRoundRect(r, radii, Path.Direction.CW);
            c.drawPath(way, p);
        } else {
            float round = Math.min(radius, Math.min(r.width(), r.height()) / 2);
            c.drawRoundRect(r, round, round, p);
        }
    }

    @Override
    public void setAlpha(int a) {
        alpha = a;
    }

    @Override
    public void setColorFilter(ColorFilter f) {
    }

    @Override
    public int getOpacity() {
        return -3;
    }
}
