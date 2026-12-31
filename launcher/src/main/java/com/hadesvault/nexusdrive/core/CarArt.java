/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** Cars from above, 100 x 214 units large, front at the top. For pictures that are made once, not for onDraw. */
public final class CarArt {
    private static final String BODY = "M0-107C20-107 33-103 39-93C45-82 46.500-66 46.500-48C46.500-40 44.500-32 44.500-20V36"
            + "C44.500 48 47 56 47 70C47 88 44 98 34 103C24 107 12 107 0 107S-24 107-34 103C-44 98-47 88-47 70"
            + "C-47 56-44.500 48-44.500 36V-20C-44.500-32-46.500-40-46.500-48C-46.500-66-45-82-39-93C-33-103-20-107 0-107z";
    private static final String MIRRORS = "M-43-30l-13 3c-3 3-3 8 0 10l13-2zM43-30l13 3c3 3 3 8 0 10l-13-2z";
    private static final String[] WINDOWS = {"M-37-36C-19-49 19-49 37-36L30-7C12-13-12-13-30-7z",
            "M-29 60C-12 64 12 64 29 60L34 80C14 88-14 88-34 80z",
            "M-41-29L-34-3V20H-39.500C-40.500 4-41.500-14-41-29zM-39.500 24H-34V56L-39.500 72C-40.500 60-40 40-39.500 24z"
                    + "M41-29L34-3V20H39.500C40.500 4 41.500-14 41-29zM39.500 24H34V56L39.500 72C40.500 60 40 40 39.500 24z"};
    private static final int LAMPS = 0xFFFFFFFF;
    /** Dark red, unlit: a red light would look like a warning. */
    private static final int TAIL_LAMPS = 0xFF7C5055;

    private CarArt() {
    }

    /**
     * The own car.
     *
     * @param x     of its middle
     * @param scale pixels of one unit
     * @param turn  in degrees, clockwise
     */
    public static void own(Material m, float x, float y, float scale, float turn) {
        Palette p = m.p;
        begin(m, x, y, scale, turn);
        body(m, p.own0, p.own1, p.ownMiddle);
        m.fill(Shapes.path(BODY), Material.down(-107, 107, new int[]{0x1A000000, 0, 0, 0x29000000}, new float[]{0, 0.12f, 0.82f, 1}));
        m.line(Shapes.path("M-30-92C-31-74-35-58-37-44M30-92C31-74 35-58 37-44"), 1.8f, Palette.part(p.own1, 0.7f));
        m.line(Shapes.path("M-34 90C-14 97 14 97 34 90"), 1.6f, Palette.part(p.own1, 0.7f));
        windows(m, p.glass0, p.glass1);
        m.fill(Shapes.path("M-30-3C-12-9 12-9 30-3V56C12 60-12 60-30 56z"), Material.down(-7.5f, 59, 0xFFFFFFFF, 0xFFE4E5E9));
        m.line(Shapes.path("M-38-88C-36-96-30-100-22-102M38-88C36-96 30-100 22-102"), 5, LAMPS);
        m.line(Shapes.path("M-42 88C-40 96-34 99-25 101M42 88C40 96 34 99 25 101"), 4, TAIL_LAMPS);
        m.canvas.restore();
    }

    /** A car beside the own one. */
    public static void other(Material m, float x, float y, float scale, float turn) {
        begin(m, x, y, scale, turn);
        body(m, m.p.other0, m.p.other1, m.p.otherMiddle);
        windows(m, m.p.otherGlass, m.p.otherGlass);
        m.canvas.restore();
    }

    /** For the test: throws when one of the long paths cannot be read. */
    static void check() {
        Shapes.path(BODY);
        Shapes.path(MIRRORS);
        for (String w : WINDOWS) Shapes.path(w);
    }

    private static void begin(Material m, float x, float y, float scale, float turn) {
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.rotate(turn);
        m.canvas.scale(scale, scale);
    }

    private static void body(Material m, int color, int sides, int middle) {
        Path body = Shapes.path(BODY);
        // The canvas is scaled: a dp would count twice.
        m.canvas.save();
        m.canvas.translate(0, 6);
        m.canvas.drawPath(body, m.blurred(5 / m.dp, 0.6f));
        m.canvas.restore();
        m.fill(Shapes.path(MIRRORS), sides);
        m.fill(body, Material.across(-47, 47, new int[]{sides, color, middle, color, sides}, new float[]{0, 0.14f, 0.5f, 0.86f, 1}));
    }

    private static void windows(Material m, int glass, int shine) {
        RectF b = new RectF();
        for (String w : WINDOWS) {
            Path path = Shapes.path(w);
            path.computeBounds(b, true);
            // Across a box that is not square the light turns with it, as in the drawings of the design.
            float dx = 0.35f / b.width();
            float dy = 1 / b.height();
            float k = 1.1225f / (dx * dx + dy * dy);
            m.fill(path, new LinearGradient(b.left, b.top, b.left + dx * k, b.top + dy * k, new int[]{shine, glass, glass},
                    new float[]{0, 0.6f, 1}, Shader.TileMode.CLAMP));
        }
    }
}
