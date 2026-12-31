/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Still;

/** What lies in the tile of the menu: the area of "all apps", and the line before the settings. */
final class RailStill implements Still {
    /** From the end of the rail to the line, and to the middle of the sign of the settings, in dp. */
    static final int LINE = 72;
    static final int SIGN = 36;
    private final boolean open;

    /** @param open the list of all apps is on the screen, so its key is the chosen one */
    RailStill(boolean open) {
        this.open = open;
    }

    @Override
    public void draw(Material m, int w, int h) {
        float in = 6 * m.dp;
        float size = 52 * m.dp;
        boolean upright = h > w;
        float wide = upright ? w - 2 * in : size;
        float high = upright ? size : h - 2 * in;
        if (open) m.key(in, in, wide, high, 14 * m.dp);
        else m.soft(in, in, wide, high);
        float edge = 12 * m.dp;
        if (upright) m.across(edge, h - LINE * m.dp, w - 2 * edge);
        else m.upright(w - LINE * m.dp, edge, h - 2 * edge);
    }
}
