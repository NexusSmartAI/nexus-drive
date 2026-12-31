/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.hadesvault.nexusdrive.core.CarArt;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews.Side;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.nexusdrive.core.Views.View;

/**
 * The view from above that a 360 app shows, as a drawing: the own car with its four cameras between two others, in a raised
 * ring. Nothing moves in it, so that nobody takes it for a live picture. It changes only with the views that Radar watches:
 * blue ring and light stand for a watched view, dashes for one that is not, and quiet grey when Radar says nothing.
 */
final class CameraArt {
    private static final int RADIUS = 164;
    private static final int GROOVE = 155;
    private static final int INSIDE = 146;
    private static final int CAMERA = 0xFF101012;
    /** How far a camera at the front or the rear sees, and one at a side. */
    private static final int REACH = 82;
    private static final int REACH_SIDE = 150;
    /** Around 0,0. */
    private static final String SIGN = "M-10 -6H5a2 2 0 0 1 2 2V4a2 2 0 0 1 -2 2H-10a2 2 0 0 1 -2 -2V-4a2 2 0 0 1 2 -2z"
            + "M7 -1.5L12 -4.5V4.5L7 1.5";
    private static final String CROSS = "M-11 9L10 -10";

    private CameraArt() {
    }

    static Still still(CameraFit f, Views v) {
        return (m, w, h) -> {
            if (f.radius > 0) draw(m, v, w / 2f, f.artY * m.dp, f.radius * m.dp / RADIUS);
            if (f.line > 0) m.across(ArtTile.SIDE * m.dp, f.line * m.dp, w - 2 * ArtTile.SIDE * m.dp);
        };
    }

    /** @param k pixels of one unit */
    private static void draw(Material m, Views v, float x, float y, float k) {
        Palette p = m.p;
        m.disc(x, y, RADIUS * k);
        m.ring(x, y, GROOVE * k, 8 * k, p.groove);
        arc(m, x, y, k, 0, v.at(Side.FRONT));
        arc(m, x, y, k, 90, v.at(Side.RIGHT));
        arc(m, x, y, k, 180, v.at(Side.REAR));
        arc(m, x, y, k, 270, v.at(Side.LEFT));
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
        beam(m, x, y - 88 * k, REACH * k, 0, v.at(Side.FRONT));
        beam(m, x + 38 * k, y, REACH_SIDE * k, 90, v.at(Side.RIGHT));
        beam(m, x, y + 88 * k, REACH * k, 180, v.at(Side.REAR));
        beam(m, x - 38 * k, y, REACH_SIDE * k, 270, v.at(Side.LEFT));
        CarArt.other(m, x - 118 * k, y + 10 * k, 0.8f * k, 0);
        CarArt.other(m, x + 118 * k, y + 10 * k, 0.8f * k, 0);
        if (v.at(Side.FRONT) == View.NOT) dark(m, x, y - 88 * k, REACH * k, 0, k);
        if (v.at(Side.RIGHT) == View.NOT) dark(m, x + 38 * k, y, REACH_SIDE * k, 90, k);
        if (v.at(Side.REAR) == View.NOT) dark(m, x, y + 88 * k, REACH * k, 180, k);
        if (v.at(Side.LEFT) == View.NOT) dark(m, x - 38 * k, y, REACH_SIDE * k, 270, k);
        CarArt.own(m, x, y, 0.86f * k, 0);
        camera(m, x, y - 92 * k, k, v.at(Side.FRONT));
        camera(m, x, y + 92 * k, k, v.at(Side.REAR));
        camera(m, x - 41 * k, y - 8 * k, k, v.at(Side.LEFT));
        camera(m, x + 41 * k, y - 8 * k, k, v.at(Side.RIGHT));
        if (v.at(Side.FRONT) == View.NOT) sign(m, x, y - 119 * k, k);
        if (v.at(Side.RIGHT) == View.NOT) sign(m, x + 98 * k, y, k);
        if (v.at(Side.REAR) == View.NOT) sign(m, x, y + 119 * k, k);
        if (v.at(Side.LEFT) == View.NOT) sign(m, x - 98 * k, y, k);
        m.wellEdge(x - in, y - in, 2 * in, 2 * in, in, Material.INNER);
        m.canvas.restore();
        float edge = GROOVE * k - 4 * k;
        m.ring(x, y, (in + edge) / 2, edge - in, Material.down(y - RADIUS * k, y + RADIUS * k, p.ring0, p.ring1));
        m.lip(x - in, y - in, 2 * in, 2 * in, in);
    }

    /** @param side the middle of the arc in degrees, 0 is the front, clockwise */
    private static void arc(Material m, float x, float y, float k, int side, View v) {
        Path line = Shapes.arc(x, y, GROOVE * k, side - 29, side + 29);
        if (v == View.YES) {
            m.lit(line, 5 * k, m.p.view0, m.p.view1);
        } else if (v == View.PARTLY) {
            RectF b = new RectF();
            line.computeBounds(b, true);
            Paint pen = m.pen(2.5f * k, Material.down(b.top, Math.max(b.top + 1, b.bottom), m.p.view0, m.p.view1));
            m.canvas.drawPath(line, Material.dashed(pen, k, 7 * k, Paint.Cap.ROUND));
        } else if (v == View.UNKNOWN) {
            m.line(line, 5 * k, Palette.part(m.p.edge, 0.3f));
        } else {
            m.canvas.drawPath(line, Material.dashed(m.pen(5 * k, Palette.part(m.p.edge, 0.75f)), 3 * k, 9 * k, Paint.Cap.BUTT));
        }
    }

    /** A view that is not watched: dark and hatched, over whatever is drawn there. */
    private static void dark(Material m, float x, float y, float reach, int side, float k) {
        m.canvas.save();
        m.canvas.clipPath(Shapes.slice(x, y, reach, side - 42, side + 42));
        m.canvas.drawColor(Palette.part(0xFF000000, 0.62f));
        Path lines = new Path();
        for (float q = -2 * reach; q < 2 * reach; q += 13 * k) {
            lines.moveTo(x + q - reach, y + reach);
            lines.lineTo(x + q + reach, y - reach);
        }
        m.line(lines, 1.6f * k, Palette.part(m.p.edge, 0.34f));
        m.canvas.restore();
    }

    /** A camera that is crossed out. It stands upright at every side. */
    private static void sign(Material m, float x, float y, float k) {
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.scale(1.15f * k, 1.15f * k);
        m.line(Shapes.path(SIGN), 1.9f, m.p.text);
        m.line(Shapes.path(CROSS), 5, CAMERA);
        m.line(Shapes.path(CROSS), 2.1f, m.p.text);
        m.canvas.restore();
    }

    /** What one camera sees; nothing when Radar does not look at it. */
    private static void beam(Material m, float x, float y, float far, int side, View v) {
        if (!v.watched()) return;
        float reach = v == View.PARTLY ? 0.8f * far : far;
        float light = v == View.PARTLY ? 0.6f : 1;
        int c = m.p.beam;
        m.fill(Shapes.slice(x, y, reach, side - 42, side + 42), Material.around(x, y, reach,
                new int[]{Palette.part(c, 0.55f * light), Palette.part(c, 0.2f * light), Palette.part(c, 0)}, new float[]{0, 0.55f, 1}));
    }

    private static void camera(Material m, float x, float y, float k, View v) {
        m.circle(x, y, 4.6f * k, CAMERA);
        m.ring(x, y, 4.6f * k, 2.6f * k, v.watched() ? m.p.lens : m.p.edge);
    }
}
