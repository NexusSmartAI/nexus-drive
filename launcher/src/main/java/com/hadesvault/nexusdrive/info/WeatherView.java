/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** The temperature of now beside the sign of the sky, which is in the picture behind the screen, see WeatherArt. */
@SuppressLint("ViewConstructor")
final class WeatherView extends View {
    private final Palette palette;
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String temperature = "";
    private String age = "";
    private float x;
    private float numberY;
    private float ageY;

    WeatherView(Context c, Palette p) {
        super(c);
        palette = p;
        number.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        number.setFontFeatureSettings("tnum");
        small.setColor(p.textDim);
        setFocusable(true);
        setForeground(Ui.touchArea(c, 0, p.text));
    }

    /** @param age of an old report, else "". Then the number is grey as well */
    void set(String temperature, String age, String spoken) {
        setContentDescription(spoken);
        if (temperature.equals(this.temperature) && age.equals(this.age)) return;
        this.temperature = temperature;
        this.age = age;
        number.setColor(age.isEmpty() ? palette.text : palette.textDim);
        arrange();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        if (getWidth() == 0 || getHeight() == 0) return;
        WeatherPlan at = new WeatherPlan(getWidth(), getHeight());
        x = at.x + 92 * at.k;
        numberY = at.y + 75 * at.k;
        number.setTextSize(Math.max(37 * at.k, Ui.sp(getContext(), Ui.TEXT_MIN)));
        // Four characters, such as -12 or 104 with the degree sign, come close to the ring.
        number.setTextScaleX(1);
        float room = getWidth() - x;
        float wide = number.measureText(temperature);
        if (wide > room) number.setTextScaleX(Math.max(0.75f, room / wide));
        small.setTextSize(Math.max(18 * at.k, Ui.sp(getContext(), Ui.TEXT_MIN)));
        ageY = numberY + small.getTextSize() * 1.2f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawText(temperature, x, numberY, number);
        canvas.drawText(age, x, ageY, small);
    }
}
