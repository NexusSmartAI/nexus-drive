/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.core.CarArt;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.home.Dial;

/** What never moves of the trip. The car always stands at the end of its way: the bar measures nothing. Without a way it is dark. */
final class TripStill implements Still {
    // Always the same two, so that home knows when nothing has changed.
    private static final TripStill KNOWN = new TripStill(true);
    private static final TripStill UNKNOWN = new TripStill(false);

    private final boolean known;

    private TripStill(boolean known) {
        this.known = known;
    }

    static TripStill of(boolean known) {
        return known ? KNOWN : UNKNOWN;
    }

    @Override
    public void draw(Material m, int w, int h) {
        TripPlan t = new TripPlan(w, h, m.dp);
        float k = t.k;
        Dial.bake(m, t.left, t.y, t.radius, Dial.ROUND);
        m.upright(t.leftLine, t.y - 52 * k, 104 * k);
        if (!Float.isNaN(t.right)) {
            Dial.bake(m, t.right, t.y, t.radius, Dial.OPEN);
            m.upright(t.rightLine, t.y - 52 * k, 104 * k);
        }
        float top = t.y + 21.5f * k;
        m.rect(t.barLeft, top, t.barWidth, 10 * k, 5 * k, Material.down(top, top + 10 * k, m.p.well0, m.p.well1));
        m.wellEdge(t.barLeft, top, t.barWidth, 10 * k, 5 * k, 0.25f);
        if (known) m.rect(t.barLeft + 2 * k, top + 2 * k, t.barWidth - 40 * k, 6 * k, 3 * k,
                Material.down(top + 2 * k, top + 8 * k, m.p.lit0, m.p.lit1));
        CarArt.own(m, t.barLeft + t.barWidth - 28 * k, top + 5 * k, 0.27f * k, 90);
    }
}
