/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.text;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.List;

public abstract class Layout {
    public enum Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER }

    List<String> lines;
    TextPaint paint;
    int width;
    Alignment way = Alignment.ALIGN_NORMAL;
    float add;
    float times = 1;
    boolean pad = true;

    public static float getDesiredWidth(CharSequence text, TextPaint paint) {
        float w = 0;
        for (String line : text.toString().split("\n")) w = Math.max(w, paint.measureText(line));
        return w;
    }

    private float step() {
        return Math.round(paint.getFontSpacing()) * times + add;
    }

    public int getLineCount() {
        return lines.size();
    }

    public int getHeight() {
        Paint.FontMetricsInt m = paint.getFontMetricsInt();
        return Math.round((lines.size() - 1) * step()) + (pad ? m.bottom - m.top : m.descent - m.ascent);
    }

    public final int getWidth() {
        return width;
    }

    public float getLineWidth(int i) {
        return paint.measureText(lines.get(i));
    }

    public int getLineBaseline(int i) {
        Paint.FontMetricsInt m = paint.getFontMetricsInt();
        return Math.round(i * step()) - (pad ? m.top : m.ascent);
    }

    public void draw(Canvas c) {
        for (int i = 0; i < lines.size(); i++) {
            float free = width - getLineWidth(i);
            float x = way == Alignment.ALIGN_CENTER ? free / 2 : way == Alignment.ALIGN_OPPOSITE ? free : 0;
            Paint p = new Paint(paint);
            p.setTextAlign(Paint.Align.LEFT);
            c.drawText(lines.get(i), x, getLineBaseline(i), p);
        }
    }
}
