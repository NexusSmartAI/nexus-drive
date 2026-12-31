/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Theme;

/** The three small screens on the tile "Theme", each in the colours of its own theme. Only for the picture behind the page. */
final class ThemeTile {
    /** One small screen, and the field that it was drawn for, in dp. */
    private static final int WIDTH = 78;
    private static final int HEIGHT = 122;
    private static final int FIELD = 91;
    /** Free above it, and for the word below it. */
    private static final int ABOVE = 8;
    private static final int WORD = 58;

    private ThemeTile() {
    }

    /** All in pixels: the row of the three fields inside the well. The chosen one is the theme of the picture itself. */
    static void draw(Material m, float x, float y, float width, float height) {
        Theme[] all = Theme.values();
        float field = width / all.length;
        float k = Math.min(field / FIELD, (height - WORD * m.dp) / (HEIGHT + ABOVE));
        for (int i = 0; i < all.length; i++) {
            float left = x + i * field;
            boolean chosen = all[i] == m.p.theme;
            if (chosen) m.key(left, y, field, height, 11 * m.dp);
            m.canvas.save();
            m.canvas.translate(left + field / 2, y + ABOVE * k);
            m.canvas.scale(k, k);
            screen(new Material(m.canvas, Palette.of(all[i]), 1, 1280, 720));
            if (chosen) mark(m);
            m.canvas.restore();
        }
    }

    /** 0,0 is the middle of its upper edge. */
    private static void screen(Material m) {
        Palette p = m.p;
        float x = -WIDTH / 2f;
        m.shadow(x, 0, WIDTH, HEIGHT, 10, 4, 5, 0.4f);
        m.canvas.save();
        m.canvas.clipPath(Material.round(x, 0, WIDTH, HEIGHT, 10));
        if (p.land == null) {
            m.rect(x, 0, WIDTH, HEIGHT, 0, Material.down(0, HEIGHT, p.ground0, p.ground1));
        } else {
            // A part of the landscape, a little wider than it is, so that its shapes can still be told in this size.
            float k = HEIGHT / 720f * 1.02f;
            m.canvas.save();
            m.canvas.translate(x - 92, 0);
            m.canvas.scale(k * 1.35f, k);
            m.ground();
            m.canvas.restore();
        }
        m.shadow(x + 9, 69, WIDTH - 18, HEIGHT - 80, 8, 1, 2, 0.45f);
        m.rect(x + 9, 69, WIDTH - 18, HEIGHT - 80, 8, Material.down(69, 69 + HEIGHT - 80, p.tile0, p.tile1));
        m.frame(x + 9, 69, WIDTH - 18, HEIGHT - 80, 8, 1, 0x33FFFFFF);
        m.shadow(-24, 12, 48, 48, 24, 3, 5, 0.45f);
        m.circle(0, 36, 24, Material.down(12, 60, p.ring0, p.ring1));
        m.ring(0, 36, 18, 5, p.groove);
        m.lit(Shapes.arc(0, 36, 18, -135, 20), 5);
        m.circle(0, 36, 13.5f, p.face0);
        m.canvas.restore();
        m.frame(x, 0, WIDTH, HEIGHT, 10, 1, 0x33FFFFFF);
    }

    /** A frame and a tick, so that the choice can be told without its colour. */
    private static void mark(Material of) {
        Material m = new Material(of.canvas, of.p, 1, 1280, 720);
        Palette p = m.p;
        // The line lies half outside of the small screen.
        m.frame(-42, -3, 84, 128, 13, 3, p.accent);
        float x = 34.5f;
        m.circle(x, 6, 11, Material.down(-5, 17, p.button0, p.button1));
        m.ring(x, 6, 11, 2, p.key0);
        m.canvas.save();
        m.canvas.translate(x, 6);
        m.line(Shapes.path("M-5 0l3.5 3.7 6.5-7"), 2.6f, p.onAccent);
        m.canvas.restore();
    }
}
