/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * An evening by a lake, our own drawing: sky, far mountains behind the upper edge of the tiles, water with the last light, and
 * near hills. It is drawn on a field of 1280 x 720. Only for the background, it takes some tenths of a second on a player.
 */
final class Landscape {
    private static final float WIDTH = 1280;
    private static final float HEIGHT = 720;
    /** Beyond the edges, so that nothing ends there. */
    private static final float OVER = 80;
    /** The blurred copy is so many times smaller. It is soft, so nobody sees that. */
    static final int SMALL = 4;
    /** As in SVG, on the field of 1280 x 720. */
    private static final float SOFT = 15;
    /** Peaks of the far mountains: place and height. They stand between the clock, the speed, the date and the signs. */
    private static final float[] PEAKS = {-80, .5f, 60, .75f, 130, 1, 215, .7f, 330, .35f, 470, 1, 545, .5f, 590, .75f, 625, .9f,
            680, 1.22f, 745, .8f, 850, .25f, 925, .55f, 960, .45f, 1060, .9f, 1100, .85f, 1185, 1.25f, 1290, .95f, 1360, .6f};

    private final Palette.Land land;
    private final int width;
    private final int height;
    private Bitmap blurred;

    Landscape(Palette.Land land, int width, int height) {
        this.land = land;
        this.width = width;
        this.height = height;
    }

    /** Fills the whole canvas. A screen of another shape shows a part of it, never a stretched one. */
    void draw(Canvas c) {
        paint(c, width, height);
    }

    /** The same place of the landscape, as it shines through a tile. */
    void drawBlurred(Canvas c) {
        if (blurred == null) blurred = blur();
        c.drawBitmap(blurred, null, new RectF(0, 0, width, height), new Paint(Paint.FILTER_BITMAP_FLAG));
    }

    private Bitmap blur() {
        int w = Math.max(1, width / SMALL);
        int h = Math.max(1, height / SMALL);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        paint(new Canvas(b), w, h);
        int[] pixels = new int[w * h];
        b.getPixels(pixels, 0, w, 0, 0, w, h);
        Blur.soften(pixels, w, h, SOFT * Math.max(w / WIDTH, h / HEIGHT));
        b.setPixels(pixels, 0, w, 0, 0, w, h);
        return b;
    }

    private void paint(Canvas c, int w, int h) {
        float k = Math.max(w / WIDTH, h / HEIGHT);
        c.save();
        c.translate((w - WIDTH * k) / 2, 0);
        c.scale(k, k);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        int[] r = land.ridge;
        fill(c, p, Material.down(-30, 64, land.sky, new float[]{0, .45f, 1}), 0);
        glow(c, p, 960, 50, 560, 60, .2f);
        path(c, p, far(), Material.down(16, 150, r[1], r[0]), 2);
        path(c, p, ridge(118, 80, 260, 8, .48f), Material.down(80, 250, r[1], r[0]), 0);
        glow(c, p, 800, 190, 560, 80, .16f);
        path(c, p, ridge(196, 64, 300, 14, .45f), Material.down(160, 300, r[2], r[1]), 0);
        path(c, p, ridge(278, 34, 240, 21, .45f), Material.down(255, 300, r[2], land.water1), 2);
        fill(c, p, Material.down(245, 560, new int[]{land.water0 & 0xFFFFFF, land.water0, land.water1}, new float[]{0, .28f, 1}), 240);
        glow(c, p, 800, 325, 600, 110, .36f);
        path(c, p, ridge(500, 120, 420, 27, .42f), Material.down(430, 680, r[3], r[4]), 0);
        path(c, p, ridge(622, 90, 360, 33, .42f), Material.down(570, 720, r[4], r[5]), 0);
        c.restore();
    }

    private static void fill(Canvas c, Paint p, Shader s, float top) {
        p.setShader(s);
        p.setMaskFilter(null);
        c.drawRect(-OVER, top == 0 ? -OVER : top, WIDTH + OVER, HEIGHT + OVER, p);
    }

    private static void path(Canvas c, Paint p, Path shape, Shader s, float soft) {
        p.setShader(s);
        p.setMaskFilter(soft == 0 ? null : new BlurMaskFilter((soft - .5f) / .57735f, BlurMaskFilter.Blur.NORMAL));
        c.drawPath(shape, p);
    }

    private void glow(Canvas c, Paint p, float x, float y, float rx, float ry, float strength) {
        p.setMaskFilter(null);
        p.setShader(Material.around(0, 0, 1, new int[]{Palette.part(land.glow, strength), Palette.part(land.glow, strength * .35f),
                land.glow & 0xFFFFFF}, new float[]{0, .5f, 1}));
        c.save();
        c.translate(x, y);
        c.scale(rx, ry);
        c.drawCircle(0, 0, 1, p);
        c.restore();
    }

    // ---- The shapes. The same numbers give the same mountains each time.

    private static double random(double n) {
        double q = Math.sin(n * 127.1 + 31.7) * 43758.5453;
        return q - Math.floor(q);
    }

    private static double noise(double x, int row) {
        double i = Math.floor(x);
        double f = x - i;
        double u = f * f * (3 - 2 * f) * .45 + f * .55;
        return random(i + row * 57) * (1 - u) + random(i + 1 + row * 57) * u;
    }

    private static Path ridge(float y, float high, float length, int row, float rough) {
        Path d = begin();
        for (int x = -80; x <= 1360; x += 6) {
            double v = 0;
            double part = 1;
            double l = length;
            for (int i = 0; i < 4; i++) {
                v += (noise((x + 400) / l, row + i * 11) - .5) * part;
                part *= rough;
                l /= 2.15;
            }
            d.lineTo(x, (float) (y - high * v));
        }
        return end(d);
    }

    /** Straight flanks with a little roughness. */
    private static Path far() {
        Path d = begin();
        for (int i = 0; i + 3 < PEAKS.length; i += 2) {
            float a = PEAKS[i];
            float b = PEAKS[i + 2];
            for (float x = a; x < b; x += 5) {
                double high = PEAKS[i + 1] + (PEAKS[i + 3] - PEAKS[i + 1]) * (x - a) / (b - a);
                d.lineTo(x, (float) (62 - 40 * high + (noise(x / 40, 91) - .5) * 4));
            }
        }
        return end(d);
    }

    private static Path begin() {
        Path d = new Path();
        d.moveTo(-OVER, HEIGHT + OVER);
        return d;
    }

    private static Path end(Path d) {
        d.lineTo(WIDTH + OVER, HEIGHT + OVER);
        d.close();
        return d;
    }
}
