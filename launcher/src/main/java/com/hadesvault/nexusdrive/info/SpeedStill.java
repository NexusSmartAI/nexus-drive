/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.Path;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;

/** What never moves of speed and compass: the raised ring with its groove and ticks, and the field with the marks. */
final class SpeedStill implements Still {
    /** Middle and height of the tile, see RingPlan. */
    private final float middle;
    private final float tile;

    SpeedStill(float middle, float tile) {
        this.middle = middle;
        this.tile = tile;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SpeedStill && ((SpeedStill) o).middle == middle && ((SpeedStill) o).tile == tile;
    }

    @Override
    public int hashCode() {
        return Float.hashCode(middle) * 31 + Float.hashCode(tile);
    }

    @Override
    public void draw(Material m, int w, int h) {
        RingPlan r = new RingPlan(w, h, m.dp, middle, tile);
        ring(m, r.x, r.y, r.k);
        if (r.compass > 0) compass(m, r.compassX, r.compassY, r.compass);
    }

    private static void ring(Material m, float x, float y, float k) {
        Palette p = m.p;
        m.disc(x, y, 101 * k);
        m.ring(x, y, 84 * k, 17 * k, p.groove);
        m.ring(x, y + 0.5f * k, 92.5f * k, Math.max(1, k), Material.down(y - 92 * k, y + 93 * k,
                new int[]{0x59000000, 0, 0x00FFFFFF, 0x21FFFFFF}, new float[]{0, 0.5f, 0.5f, 1}));
        for (int i = 0; i <= 8; i++) mark(m, x, y, -135 + i * 33.75f, 81 * k, 87 * k, 1.6f * k, Palette.part(p.faint, 0.75f));
        m.circle(x, y, 74 * k, Material.down(y - 74 * k, y + 74 * k, p.face0, p.face1));
        m.wellEdge(x - 74 * k, y - 74 * k, 148 * k, 148 * k, 74 * k, 0.6f);
    }

    private static void compass(Material m, float x, float y, float k) {
        m.wellRound(x, y, RingPlan.COMPASS * k);
        for (int i = 0; i < 24; i++) {
            boolean main = i % 6 == 0;
            mark(m, x, y, i * 15, 46 * k, (main ? 51.5f : 50) * k, (main ? 2.6f : 1.5f) * k,
                    Palette.part(m.p.text, main ? 0.75f : 0.28f));
        }
    }

    /** A short line that points to the middle. */
    private static void mark(Material m, float x, float y, float angle, float from, float to, float width, int color) {
        double a = Math.toRadians(angle - 90);
        Path line = new Path();
        line.moveTo(x + from * (float) Math.cos(a), y + from * (float) Math.sin(a));
        line.lineTo(x + to * (float) Math.cos(a), y + to * (float) Math.sin(a));
        m.line(line, width, color);
    }
}
