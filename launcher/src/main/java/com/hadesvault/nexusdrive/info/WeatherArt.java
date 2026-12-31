/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;

/** The sign of the sky and the credit. Both change only with a new report, so they belong to the picture behind the screen. */
final class WeatherArt implements Still {
    private static final String CLOUD = "M-20 24h36a14 14 0 0 0 2-27.900a21 21 0 0 0-39.500-4.300a16.200 16.200 0 0 0 1.500 32.200z";
    private static final String MOON = "M14-42a21 21 0 1 0 22 30a19 19 0 0 1-22-30z";
    /** So far a cloud goes up when something falls out of it. */
    private static final float UP = 10;

    /** From the beginning of the credit to the ring, in the units of the drawing. */
    private static final float CREDIT = 150;

    private final WeatherKind kind;
    private final boolean day;
    /** An earlier weather is grey, so that nobody takes it for the weather of now. */
    private final boolean old;
    private final String credit;
    private final float leastText;

    /** @param leastText of the credit, in pixels */
    WeatherArt(WeatherKind kind, boolean day, boolean old, String credit, float leastText) {
        this.kind = kind;
        this.day = day;
        this.old = old;
        this.credit = credit;
        this.leastText = leastText;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof WeatherArt)) return false;
        WeatherArt a = (WeatherArt) o;
        return kind == a.kind && day == a.day && old == a.old && credit.equals(a.credit) && leastText == a.leastText;
    }

    @Override
    public int hashCode() {
        return kind.hashCode() * 4 + (day ? 2 : 0) + (old ? 1 : 0);
    }

    @Override
    public void draw(Material m, int w, int h) {
        WeatherPlan at = new WeatherPlan(w, h);
        m.canvas.save();
        m.canvas.translate(at.x + 49 * at.k, at.y + 62 * at.k);
        m.canvas.scale(0.88f * at.k, 0.88f * at.k);
        sky(m);
        m.canvas.restore();

        Paint p = m.fill(m.p.textDim);
        p.setTypeface(Typeface.DEFAULT);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(Math.max(16 * at.k, leastText));
        p.setTextScaleX(1);
        // The ring of the speed lies over the right end of the tile, and the credit has to stay readable.
        float room = CREDIT * at.k;
        float wide = p.measureText(credit);
        float start = at.x + 18 * at.k;
        if (wide > room) {
            start -= 4 * at.k;
            p.setTextScaleX(Math.max(0.8f, (room + 4 * at.k) / wide));
        }
        m.canvas.drawText(credit, start, at.y + 130 * at.k, p);
        p.setTextScaleX(1);
    }

    private void sky(Material m) {
        switch (kind) {
            case UNKNOWN:
                m.rect(-23, -4.5f, 46, 9, 4.5f, m.p.textDim);
                return;
            case CLEAR:
                if (day) sun(m, 0, 0, 20);
                else moon(m, -17, 27, 1.25f);
                return;
            case PARTLY:
                if (day) sun(m, 12, -14, 15);
                else moon(m, 0, 0, 1);
                cloud(m, 0);
                return;
            case CLOUDY:
                cloud(m, 0);
                return;
            case FOG:
                cloud(m, UP);
                fall(m, "M-32 27H10M22 27H30M-22 38H-14M-2 38H26", 4);
                return;
            case SNOW:
                cloud(m, UP);
                fall(m, "M-18 26v.1M0 26v.1M18 26v.1M-9 38v.1M9 38v.1", 7);
                return;
            case THUNDER:
                cloud(m, UP);
                fall(m, "M3 12L-7 28H5L-3 42", 4.5f);
                return;
            case DRIZZLE:
                cloud(m, UP);
                fall(m, "M-10 25l-3 9M10 25l-3 9", 4);
                return;
            case RAIN:
                cloud(m, UP);
                fall(m, "M-17 24l-5 14M1 24l-5 14M19 24l-5 14", 4);
                return;
            default:
                cloud(m, UP);
                fall(m, "M-22 23l-7 19M-8 23l-7 19M6 23l-7 19M20 23l-7 19", 4.5f);
        }
    }

    private void sun(Material m, float x, float y, float r) {
        Palette p = m.p;
        int color = old ? p.textDim : p.sun1;
        m.circle(x, y, r, old ? flat(p.textDim) : Material.down(y - r, y + r, p.sun0, p.sun1));
        // Behind a cloud only the upper rays can be seen.
        for (int angle = kind == WeatherKind.CLEAR ? 45 : -180; angle <= (kind == WeatherKind.CLEAR ? 360 : 0); angle += 45) {
            m.canvas.save();
            m.canvas.translate(x, y);
            m.canvas.rotate(angle);
            m.line(Shapes.path("M" + (r + 6) + " 0h5"), 3.6f, color);
            m.canvas.restore();
        }
    }

    private void moon(Material m, float x, float y, float size) {
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.scale(size, size);
        m.fill(Shapes.path(MOON), old ? flat(m.p.textDim) : Material.down(-42, 1, m.p.moon0, m.p.moon1));
        m.canvas.restore();
    }

    private void cloud(Material m, float up) {
        Path shape = Shapes.path(CLOUD);
        shape.offset(0, -up);
        // The canvas is scaled, so a dp would count twice.
        m.canvas.save();
        m.canvas.translate(0, 3);
        m.canvas.drawPath(shape, m.blurred(2 / m.dp, 0.4f));
        m.canvas.restore();
        m.fill(shape, old ? flat(Palette.mix(m.p.textDim, 0xFF000000, 0.2f)) : Material.down(-29 - up, 24 - up, m.p.cloud0, m.p.cloud1));
    }

    private void fall(Material m, String path, float width) {
        m.line(Shapes.path(path), width, old ? m.p.textDim : m.p.accentText);
    }

    private static Shader flat(int color) {
        return Material.down(0, 1, color, color);
    }
}
