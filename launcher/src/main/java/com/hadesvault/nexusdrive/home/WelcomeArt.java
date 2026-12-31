/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

import com.hadesvault.nexusdrive.core.CarArt;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;

/**
 * The picture of the first start: the car, what its four cameras see, and two people whom they do not see. It must not look
 * as if Radar saw everything.
 */
final class WelcomeArt {
    /** Half of the size that the drawing is made for. */
    private static final int HALF_WIDTH = 290;
    private static final int HALF_HEIGHT = 176;
    private static final int CAMERA = 0xFF101012;

    private WelcomeArt() {
    }

    static void draw(Material m, int w, int h) {
        float k = Math.min(w / 2f / HALF_WIDTH, h / 2f / HALF_HEIGHT);
        m.canvas.save();
        m.canvas.translate(w / 2f, h / 2f);
        m.canvas.scale(k, k);
        beam(m, 0, -84, 100, 0);
        beam(m, 38, -8, 205, 90);
        beam(m, 0, 84, 100, 180);
        beam(m, -38, -8, 205, 270);
        CarArt.other(m, -170, -8, 0.72f, 0);
        CarArt.other(m, 170, -8, 0.72f, 0);
        CarArt.own(m, 0, 0, 0.82f, 0);
        camera(m, 0, -88);
        camera(m, 0, 88);
        camera(m, -40, -8);
        camera(m, 40, -8);
        unseen(m, 210, -138);
        unseen(m, -236, 138);
        m.canvas.restore();
    }

    private static void beam(Material m, float x, float y, float reach, int side) {
        int c = m.p.beam;
        m.fill(Shapes.slice(x, y, reach, side - 34, side + 34), Material.around(x, y, reach,
                new int[]{Palette.part(c, 0.55f), Palette.part(c, 0.2f), Palette.part(c, 0)}, new float[]{0, 0.55f, 1}));
    }

    private static void camera(Material m, float x, float y) {
        m.circle(x, y, 5, CAMERA);
        m.ring(x, y, 5, 2.6f, m.p.accent);
    }

    /** Somebody from above, walking, in a dashed ring with a question mark. */
    private static void unseen(Material m, float x, float y) {
        Palette p = m.p;
        Path legs = new Path();
        legs.moveTo(x - 7, y);
        legs.lineTo(x - 7, y + 13);
        legs.moveTo(x + 7, y);
        legs.lineTo(x + 7, y - 13);
        m.line(legs, 7, p.other1);
        m.rect(x - 17, y - 7, 34, 14, 7, p.otherMiddle);
        m.circle(x, y, 7.5f, p.textDim);
        Paint dashes = m.pen(2, p.textDim);
        dashes.setPathEffect(new DashPathEffect(new float[]{7, 6}, 0));
        m.canvas.drawCircle(x, y, 30, dashes);
        dashes.setPathEffect(null);
        Paint mark = m.fill(p.text);
        mark.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mark.setTextSize(26);
        mark.setTextAlign(Paint.Align.CENTER);
        m.canvas.drawText("?", x + 48, y + 9, mark);
    }
}
