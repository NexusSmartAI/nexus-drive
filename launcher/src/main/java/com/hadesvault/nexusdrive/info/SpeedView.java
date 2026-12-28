/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

/** The speed as one large number, its unit, and a thin bar that fills with the speed. */
final class SpeedView extends View {
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int track;
    private final int fill;
    private final int numberColor;
    private final int dimColor;
    private String speed = Units.DASH;
    private String below = "";
    private float part;
    private float numberY;
    private float labelY;
    private float barY;
    private float barLeft;
    private float barRight;

    SpeedView(Context c, Palette p) {
        super(c);
        numberColor = p.text;
        dimColor = p.textDim;
        track = p.line;
        fill = p.accent;
        number.setTextAlign(Paint.Align.CENTER);
        number.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        number.setFontFeatureSettings("tnum");
        label.setTextAlign(Paint.Align.CENTER);
        label.setColor(p.textDim);
        bar.setStrokeCap(Paint.Cap.ROUND);
        bar.setStrokeWidth(Ui.dp(c, 4));
    }

    /**
     * @param speed ready text, or a dash
     * @param below the unit, or why there is no speed
     * @param part  share of the bar, 0 to 1
     */
    void set(String speed, String below, float part) {
        if (speed.equals(this.speed) && below.equals(this.below) && part == this.part) return;
        boolean labelChanged = !below.equals(this.below);
        this.speed = speed;
        this.below = below;
        this.part = Math.max(0, Math.min(1, part));
        if (labelChanged) fitLabel();
        setContentDescription(speed + " " + below);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        float pad = Ui.dp(getContext(), Ui.GAP);
        float labelBase = Math.max(Ui.sp(getContext(), Ui.TEXT_MIN), Math.min(h * 0.1f, Ui.sp(getContext(), 30)));
        label.setTextSize(labelBase);
        float below = labelBase * 1.3f + pad;
        float room = h - 2 * pad - below;
        // Figures are about 0.72 of the text size high; three of them about 1.75 wide.
        number.setTextSize(Math.max(Ui.sp(getContext(), 24), Math.min(room / 0.76f, (w - 2 * pad) / 1.85f)));
        float digits = number.getTextSize() * 0.72f;
        float top = pad + Math.max(0, (room - digits) / 2);
        numberY = top + digits;
        labelY = Math.min(numberY + labelBase * 1.35f, h - pad * 1.6f);
        barY = Math.min(labelY + labelBase * 0.35f + pad * 0.7f, h - pad * 0.5f);
        float half = Math.min(w / 2f - 2 * pad, number.getTextSize() * 0.95f);
        barLeft = w / 2f - half;
        barRight = w / 2f + half;
        fitLabel();
    }

    /** Makes a long line, such as "Searching for GPS", as small as needed. */
    private void fitLabel() {
        if (getWidth() == 0) return;
        label.setTextScaleX(1);
        float room = getWidth() - Ui.dp(getContext(), Ui.GAP);
        float wide = label.measureText(below);
        if (wide > room) label.setTextScaleX(Math.max(0.6f, room / wide));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float x = getWidth() / 2f;
        number.setColor(speed.equals(Units.DASH) ? dimColor : numberColor);
        canvas.drawText(speed, x, numberY, number);
        canvas.drawText(below, x, labelY, label);
        bar.setColor(track);
        canvas.drawLine(barLeft, barY, barRight, barY, bar);
        if (part > 0) {
            bar.setColor(fill);
            canvas.drawLine(barLeft, barY, barLeft + (barRight - barLeft) * part, barY, bar);
        }
    }
}
