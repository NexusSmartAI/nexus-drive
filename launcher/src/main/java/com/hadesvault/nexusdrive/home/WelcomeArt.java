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
    private static final int RING = 34;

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
        unseen(m, 206, -136);
        unseen(m, -240, 136);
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

    /** Somebody who walks, in a dashed ring with a question mark. Seen from the side, so that he is known at a glance. */
    private static void unseen(Material m, float x, float y) {
        Palette p = m.p;
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.scale(0.82f, 0.82f);
        m.line(Shapes.path("M2 7L5 17 10 26.5l3.5-.5"), 5.6f, p.other0);
        m.line(Shapes.path("M4.5-11.5L9.5-3 13.5 2.5"), 4.2f, p.other0);
        m.line(Shapes.path("M-1.5 7L-3.5 17-8 27h4"), 5.8f, p.textDim);
        m.fill(Shapes.path("M-7.5-8C-7.5-13.5-4-15.5 0-15.5S7.5-13.5 7.5-8L6 9.5Q0 11.5-6 9.5z"), p.textDim);
        m.line(Shapes.path("M-5.5-11L-9.5-2-7 5.5"), 4.4f, Palette.mix(p.textDim, p.text, 0.3f));
        m.rect(-2.2f, -19, 4.4f, 6, 2, p.textDim);
        m.circle(0.6f, -23.5f, 5.9f, Palette.mix(p.textDim, p.text, 0.3f));
        m.canvas.restore();
        Paint dashes = m.pen(2, p.textDim);
        dashes.setPathEffect(new DashPathEffect(new float[]{7, 6}, 0));
        m.canvas.drawCircle(x, y, RING, dashes);
        dashes.setPathEffect(null);
        Paint mark = m.fill(p.text);
        mark.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mark.setTextSize(26);
        mark.setTextAlign(Paint.Align.CENTER);
        m.canvas.drawText("?", x + RING + 18, y + 9, mark);
    }
}
