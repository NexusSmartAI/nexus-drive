/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Still;

import java.util.ArrayList;
import java.util.List;

/** The picture behind the home screen: first all tiles with their shadows, then what each card has drawn on its own. */
final class HomeStill implements Still {
    private static final class Part {
        final int x;
        final int y;
        final int width;
        final int height;
        /** Corners of the tile; negative for no tile. */
        final float radius;
        /** Null for only a tile. */
        final Still art;

        Part(int x, int y, HomePlan.Box b, float radius, Still art) {
            this.x = x + b.left;
            this.y = y + b.top;
            width = b.width;
            height = b.height;
            this.radius = radius;
            this.art = art;
        }
    }

    private final List<Part> parts = new ArrayList<>();
    private final int x;
    private final int y;

    /** @param x where the corner of all boxes lies in the picture */
    HomeStill(int x, int y) {
        this.x = x;
        this.y = y;
    }

    void tile(HomePlan.Box box, float radius, Still art) {
        parts.add(new Part(x, y, box, radius, art));
    }

    /** Only the drawing, for a card that shares its tile. */
    void art(HomePlan.Box box, Still art) {
        if (art != null) parts.add(new Part(x, y, box, -1, art));
    }

    @Override
    public void draw(Material m, int w, int h) {
        for (Part p : parts) {
            if (p.radius >= 0) m.tile(p.x, p.y, p.width, p.height, p.radius);
        }
        for (Part p : parts) {
            if (p.art == null) continue;
            m.canvas.save();
            m.canvas.translate(p.x, p.y);
            p.art.draw(m, p.width, p.height);
            m.canvas.restore();
        }
    }
}
