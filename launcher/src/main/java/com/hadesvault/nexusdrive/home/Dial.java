/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

/** A small round dial: a lit arc on a track, a value in the middle and its unit below. bake() draws what never moves. */
public final class Dial {
    /** Its radius in the drawing, in dp. All other measures below belong to this size. */
    public static final float RADIUS = 58;
    /** A scale with an open lower end. */
    public static final float OPEN = 270;
    /** A whole turn, for time. */
    public static final float ROUND = 360;
    private static final float TRACK = 50;
    private static final float LINE = 6;
    /** How wide the words in it may be. */
    private static final float ROOM = 84;
    private static final float LEAST_UNIT = 15;

    private final LitArc arc;
    private final Paint value = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unit = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;
    private final int dimColor;
    private final float leastUnit;
    private final boolean signed;
    private final float size;
    private String text = Units.DASH;
    private String below = "";
    private float x;
    private float y;
    private float k;
    private float unitY;

    /**
     * @param signed there is a sign or a word above the value
     * @param size   of the value, in dp
     */
    public Dial(Context c, Palette p, boolean signed, float size) {
        arc = new LitArc(p);
        color = p.text;
        dimColor = p.textDim;
        this.signed = signed;
        this.size = size;
        leastUnit = Ui.sp(c, LEAST_UNIT);
        value.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        value.setFontFeatureSettings("tnum");
        value.setTextAlign(Paint.Align.CENTER);
        unit.setTextAlign(Paint.Align.CENTER);
        unit.setColor(p.textDim);
    }

    /** @param radius in pixels; 0 hides it */
    public void place(float x, float y, float radius, float range) {
        this.x = x;
        this.y = y;
        k = radius / RADIUS;
        arc.place(x, y, TRACK * k, LINE * k, start(range), range);
        fit();
    }

    /** @param part share of the scale, NaN for none. @return whether it has to be drawn again */
    public boolean set(String text, String below, float part) {
        boolean moved = arc.set(part);
        if (text.equals(this.text) && below.equals(this.below)) return moved;
        this.text = text;
        this.below = below;
        fit();
        return true;
    }

    private void fit() {
        if (k <= 0) return;
        value.setColor(text.equals(Units.DASH) ? dimColor : color);
        value.setTextSize((signed && text.length() > 3 && !text.contains(".") ? 26 : size) * k);
        float wide = value.measureText(text);
        if (wide > ROOM * k) value.setTextSize(value.getTextSize() * ROOM * k / wide);
        unit.setTextSize(Math.max(17 * k, leastUnit));
        unit.setTextScaleX(1);
        wide = unit.measureText(below);
        // Lower down the circle is narrower.
        float room = 74 * k;
        if (wide > room) unit.setTextScaleX(Math.max(0.7f, room / wide));
        float base = y + (signed ? 13 : 8) * k;
        unitY = Math.max(y + (signed ? 34 : 29) * k, base + unit.getTextSize() * 0.75f + 4 * k);
    }

    public void draw(Canvas c) {
        if (k <= 0) return;
        arc.draw(c);
        c.drawText(text, x, y + (signed ? 13 : 8) * k, value);
        c.drawText(below, x, unitY, unit);
    }

    private static float start(float range) {
        return range >= ROUND ? 0 : -range / 2;
    }

    /** The sunken field and the track. In a Still. */
    public static void bake(Material m, float x, float y, float radius, float range) {
        float k = radius / RADIUS;
        m.wellRound(x, y, radius);
        m.line(Shapes.arc(x, y, TRACK * k, start(range), start(range) + range), LINE * k, 0x1AFFFFFF);
    }

    /** What the value is, above it. In a Still. @param word used without a sign */
    public static void bakeSign(Material m, float x, float y, float radius, Drawable sign, String word) {
        float k = radius / RADIUS;
        if (sign != null) {
            int half = Math.round(Math.max(9.6f * k, 8 * m.dp));
            int left = Math.round(x) - half;
            int top = Math.round(y - 24 * k) - half;
            sign.setTint(m.p.textDim);
            sign.setBounds(left, top, left + 2 * half, top + 2 * half);
            sign.draw(m.canvas);
            return;
        }
        Paint p = m.fill(m.p.textDim);
        p.setTypeface(Typeface.DEFAULT);
        p.setTextSize(Math.max(15 * k, 13 * m.dp));
        p.setTextAlign(Paint.Align.CENTER);
        float wide = p.measureText(word);
        p.setTextScaleX(wide > 72 * k ? Math.max(0.7f, 72 * k / wide) : 1);
        m.canvas.drawText(word, x, y - 19 * k, p);
        p.setTextScaleX(1);
    }
}
