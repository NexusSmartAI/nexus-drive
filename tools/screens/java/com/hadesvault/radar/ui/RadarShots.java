/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.ui;

import android.view.View;

import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.home.Players;
import com.hadesvault.radar.core.Radar;
import com.hadesvault.radar.host.R;
import com.hadesvault.radar.RadarHost;

import java.awt.image.BufferedImage;

import screens.Shots;
import screens.Stage;

/** The pages of Radar as the launcher opens them, in its theme. Radar itself does not run. */
final class RadarShots {
    static void shots(Shots s) {
        for (Theme t : Theme.values()) {
            String n = Players.number(t) + "-radar-";
            s.add(n + "live", () -> page(t, 0));
            s.add(n + "cameras", () -> page(t, R.string.nav_cameras));
            s.add(n + "features", () -> page(t, R.string.nav_features));
            s.add(n + "alerts", () -> page(t, R.string.nav_alerts));
            s.add(n + "settings", () -> page(t, R.string.nav_settings));
        }
        for (int[] z : new int[][]{{1024, 600}, {800, 480}}) {
            s.add("radar-live-" + z[0], z[0], z[1], 1, () -> page(Theme.DUSK, 0));
            s.add("radar-settings-" + z[0], z[0], z[1], 1, () -> page(Theme.DUSK, R.string.nav_settings));
        }
    }

    private static BufferedImage page(Theme t, int name) throws Exception {
        Players.with(t);
        RadarHost.use(new RadarHost() {
            @Override
            public boolean ownApp() {
                return false;
            }
        });
        Radar.get(Stage.app()).settings().noticeRead = true;
        MainActivity a = Stage.start(MainActivity.class, RadarPages.intent(Stage.app(), t.name(), false));
        BufferedImage out = Stage.picture(a);
        if (name == 0) return out;
        View v = Stage.text(a.getWindow().getDecorView(), a.getString(name));
        while (!v.hasOnClickListeners()) v = (View) v.getParent();
        v.performClick();
        return Stage.picture(a);
    }
}
