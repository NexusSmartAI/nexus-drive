/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.graphics.Path;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;

/** What never moves of speed and compass: the raised dial with its groove and ticks, and the field with the marks. */
final class SpeedStill implements Still {
    static final SpeedStill ONE = new SpeedStill();
    private static final int TICKS = 8;

    private SpeedStill() {
    }

    @Override
    public void draw(Material m, int w, int h) {
        SpeedPlan s = new SpeedPlan(w, h, m.dp);
        dial(m, s);
        if (s.compass > 0) compass(m, s.compassX, s.compassY, s.compass);
    }

    private static void dial(Material m, SpeedPlan s) {
        Palette p = m.p;
        float k = s.k;
        m.raised(s.left, s.top, s.width, s.height, s.height / 2);
        Path groove = new Path();
        SpeedView.groove(groove, s, 1);
        m.line(groove, 10 * k, p.groove);
        groove.offset(0, 0.8f * k);
        m.line(groove, 10 * k, Material.down(s.top, s.top + s.height, 0x00FFFFFF, 0x0DFFFFFF));
        for (int i = 1; i < TICKS; i++) {
            float[] at = s.at((float) i / TICKS);
            float half = 2.4f * k;
            Path tick = new Path();
            tick.moveTo(at[0] - at[2] * half, at[1] - at[3] * half);
            tick.lineTo(at[0] + at[2] * half, at[1] + at[3] * half);
            m.line(tick, 1.6f * k, Palette.part(p.faint, 0.8f));
        }
        float in = SpeedPlan.FACE * k;
        float w = s.width - 2 * in;
        float h = s.height - 2 * in;
        m.rect(s.left + in, s.top + in, w, h, h / 2, Material.down(s.top + in, s.top + in + h, p.face0, p.face1));
        m.wellEdge(s.left + in, s.top + in, w, h, h / 2, 0.55f);
    }

    private static void compass(Material m, float x, float y, float k) {
        m.wellRound(x, y, SpeedPlan.COMPASS * k);
        for (int i = 0; i < 24; i++) {
            boolean main = i % 6 == 0;
            mark(m, x, y, i * 15, 42 * k, (main ? 47.5f : 46) * k, (main ? 2.6f : 1.5f) * k,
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
