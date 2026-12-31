/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.Shader;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;

/** A phone with a steering wheel in front of it: the way into the app for CarPlay or Android Auto. No sign of a maker. */
final class PhoneArt {
    /** Half of the drawing with its size 1, from its middle, in units of its own. */
    static final float HALF_WIDTH = 90;
    static final float HALF_HEIGHT = 141;
    private static final int WIDE = 136;
    private static final int HIGH = 270;
    private static final int BLACK = 0xFF0B0B0D;
    /** Apps on its screen, only as coloured squares: blue, green, pink, white, sea, grey. */
    private static final int[][] SQUARES = {{0xFF5FB0FF, 0xFF2C7BE5}, {0xFF62D08A, 0xFF2FA45C}, {0xFFF28AAE, 0xFFD9517F},
            {0xFFF4F4F6, 0xFFC9CAD0}, {0xFF5CD0D6, 0xFF2A9CA8}, {0xFF8E9099, 0xFF5F6169}};
    private static final int[] ORDER = {0, 1, 2, 3, 4, 5, 4, 3, 0};

    private PhoneArt() {
    }

    static Still still(PhoneFit f) {
        return (m, w, h) -> {
            if (f.scale > 0) draw(m, f.artX * m.dp, f.artY * m.dp, f.scale * m.dp);
            if (f.line > 0) m.across(ArtTile.SIDE * m.dp, f.line * m.dp, w - 2 * ArtTile.SIDE * m.dp);
        };
    }

    /** @param scale pixels of one unit */
    private static void draw(Material m, float x, float y, float scale) {
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.scale(scale, scale);
        phone(m, -89, -140);
        wheel(m, 37, 88, 46);
        m.canvas.restore();
    }

    private static void phone(Material m, float x, float y) {
        Palette p = m.p;
        // The canvas is scaled: a dp would count twice.
        m.shadow(x, y, WIDE, HIGH, 22, 14 / m.dp, 14 / m.dp, 0.5f);
        m.shadow(x, y, WIDE, HIGH, 22, 2 / m.dp, 2 / m.dp, 0.3f);
        m.rect(x, y, WIDE, HIGH, 22, slanted(x, y, WIDE, HIGH, 1, new int[]{p.metal0, p.hub1, p.metal0}, new float[]{0, 0.5f, 1}));
        m.frame(x, y, WIDE, HIGH, 22, 1, 0x59FFFFFF);
        m.rect(x + 3.5f, y + 3.5f, WIDE - 7, HIGH - 7, 18.5f, BLACK);
        m.rect(x + 8, y + 8, WIDE - 16, HIGH - 16, 14, slanted(x + 8, y + 8, WIDE - 16, HIGH - 16, 0.5f,
                new int[]{0xFF34414F, 0xFF20272F, 0xFF17191F}, new float[]{0, 0.55f, 1}));
        m.circle(x + WIDE / 2f, y + 20, 4, BLACK);
        m.ring(x + WIDE / 2f, y + 20, 4, 1, 0x1FFFFFFF);
        for (int i = 0; i < ORDER.length; i++) {
            float left = x + 20 + i % 3 * 35;
            float top = y + 42 + i / 3 * 37;
            int[] c = SQUARES[ORDER[i]];
            m.rect(left, top, 26, 26, 6.5f, Material.down(top, top + 26, c[0], c[1]));
            m.frame(left, top, 26, 26, 6.5f, 1, 0x38FFFFFF);
        }
    }

    private static void wheel(Material m, float x, float y, float r) {
        Palette p = m.p;
        Path ring = new Path();
        ring.setFillType(Path.FillType.EVEN_ODD);
        ring.addCircle(x, y, r + 6.5f, Path.Direction.CW);
        ring.addCircle(x, y, r - 6.5f, Path.Direction.CW);
        m.shadow(ring, 8 / m.dp, 8 / m.dp, 0.55f);
        m.canvas.save();
        m.canvas.translate(x, y);
        m.fill(Shapes.path("M-43-8Q0-22 43-8V7Q20 8 9 43H-9Q-20 8-43 7z"), Material.down(-15, 43, p.spokes0, p.spokes1));
        m.canvas.restore();
        m.ring(x, y, r, 12, Material.down(y - r, y + r, p.rim0, p.rim1));
        m.ring(x, y, r + 5.5f, 1, 0x99FFFFFF);
        m.circle(x, y - 1, 11, Material.down(y - 12, y + 10, p.hub0, p.hub1));
        m.ring(x, y - 1, 11, 1, 0x2EFFFFFF);
    }

    /**
     * Light from the upper left. Across a box that is not square it turns with the box.
     *
     * @param side how far it goes to the side, 1 for from corner to corner
     */
    private static Shader slanted(float x, float y, float w, float h, float side, int[] colors, float[] places) {
        float dx = side / w;
        float dy = 1 / h;
        float k = (side * side + 1) / (dx * dx + dy * dy);
        return new LinearGradient(x, y, x + dx * k, y + dy * k, colors, places, Shader.TileMode.CLAMP);
    }
}
