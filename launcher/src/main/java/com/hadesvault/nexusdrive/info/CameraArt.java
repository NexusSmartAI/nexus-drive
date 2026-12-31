/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.Path;

import com.hadesvault.nexusdrive.core.CarArt;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;

/**
 * The view from above that a 360 app shows, as a drawing: the own car with its four cameras between two others, in a raised
 * ring. It never changes, so that nobody takes it for a live picture.
 */
final class CameraArt {
    private static final int RADIUS = 164;
    private static final int GROOVE = 155;
    private static final int INSIDE = 146;
    private static final int CAMERA = 0xFF101012;

    private CameraArt() {
    }

    static Still still(CameraFit f) {
        return (m, w, h) -> {
            if (f.radius > 0) draw(m, w / 2f, f.artY * m.dp, f.radius * m.dp / RADIUS);
            if (f.line > 0) m.across(ArtTile.SIDE * m.dp, f.line * m.dp, w - 2 * ArtTile.SIDE * m.dp);
        };
    }

    /** @param k pixels of one unit */
    private static void draw(Material m, float x, float y, float k) {
        Palette p = m.p;
        m.disc(x, y, RADIUS * k);
        m.ring(x, y, GROOVE * k, 8 * k, p.groove);
        for (int side = 0; side < 360; side += 90) m.lit(Shapes.arc(x, y, GROOVE * k, side - 29, side + 29), 5 * k, p.view0, p.view1);
        float in = INSIDE * k;
        m.canvas.save();
        // A little further than the field goes: the ring is drawn over the end, so that its edge is smooth.
        float out = in + 3 * k;
        m.canvas.clipPath(Material.round(x - out, y - out, 2 * out, 2 * out, out));
        m.circle(x, y, out, Material.around(x, y, 150 * k, p.camera0, p.camera1));
        Path lanes = new Path();
        for (int side = -1; side <= 1; side += 2) {
            lanes.moveTo(x + side * 64 * k, y - 160 * k);
            lanes.lineTo(x + side * 64 * k, y + 160 * k);
        }
        m.line(lanes, 4 * k, 0x99FFFFFF);
        beam(m, x, y - 88 * k, 82 * k, 0);
        beam(m, x + 38 * k, y, 150 * k, 90);
        beam(m, x, y + 88 * k, 82 * k, 180);
        beam(m, x - 38 * k, y, 150 * k, 270);
        CarArt.other(m, x - 118 * k, y + 10 * k, 0.8f * k, 0);
        CarArt.other(m, x + 118 * k, y + 10 * k, 0.8f * k, 0);
        CarArt.own(m, x, y, 0.86f * k, 0);
        camera(m, x, y - 92 * k, k);
        camera(m, x, y + 92 * k, k);
        camera(m, x - 41 * k, y - 8 * k, k);
        camera(m, x + 41 * k, y - 8 * k, k);
        m.wellEdge(x - in, y - in, 2 * in, 2 * in, in, Material.INNER);
        m.canvas.restore();
        float edge = GROOVE * k - 4 * k;
        m.ring(x, y, (in + edge) / 2, edge - in, Material.down(y - RADIUS * k, y + RADIUS * k, p.ring0, p.ring1));
        m.lip(x - in, y - in, 2 * in, 2 * in, in);
    }

    /** What one camera sees. */
    private static void beam(Material m, float x, float y, float reach, int side) {
        int c = m.p.beam;
        m.fill(Shapes.slice(x, y, reach, side - 42, side + 42), Material.around(x, y, reach,
                new int[]{Palette.part(c, 0.55f), Palette.part(c, 0.2f), Palette.part(c, 0)}, new float[]{0, 0.55f, 1}));
    }

    private static void camera(Material m, float x, float y, float k) {
        m.circle(x, y, 4.6f * k, CAMERA);
        m.ring(x, y, 4.6f * k, 2.6f * k, m.p.lens);
    }
}
