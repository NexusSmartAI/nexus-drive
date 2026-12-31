/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.home.Players;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;

import screens.Shots;
import screens.Stage;

/** The pages about the car, with made-up values. */
final class ObdShots {
    static void shots(Shots s) {
        String[] pages = {"live", "faults", "car", "adapter"};
        for (Theme t : Theme.values()) {
            for (int i = 0; i < pages.length; i++) {
                int page = i;
                s.add(Players.number(t) + "-car-" + pages[i], () -> page(t, page));
            }
        }
        for (int[] z : new int[][]{{1024, 600}, {800, 480}}) {
            s.add("car-live-" + z[0], z[0], z[1], 1, () -> page(Theme.TEAL, 0));
            s.add("car-faults-" + z[0], z[0], z[1], 1, () -> page(Theme.TEAL, 1));
        }
    }

    private static BufferedImage page(Theme t, int page) throws Exception {
        Core core = Players.with(t);
        ObdActivity a = Stage.start(ObdActivity.class, null);
        int[] names = {R.string.obd_page_live, R.string.obd_page_faults, R.string.obd_page_car, R.string.obd_adapter};
        View tab = Stage.text(a.getWindow().getDecorView(), a.getString(names[page]));
        while (!tab.hasOnClickListeners()) tab = (View) tab.getParent();
        tab.performClick();
        LinkBoard b = ObdLink.get(core).board();
        long now = Core.elapsed();
        b.car(Protocol.UNKNOWN, Arrays.asList(Metric.values()));
        b.phase(Phase.CONNECTED);
        // The link lives as long as the process, so the last picture has left its curve.
        b.focus(null);
        b.focus(Metric.ENGINE_SPEED);
        for (int i = 0; i < 100; i++) {
            if (i < 40 || i > 50) b.value(Metric.ENGINE_SPEED, 1700 + 700 * Math.sin(i / 9.0) + 90 * Math.sin(i), now - (100 - i) * 1100);
        }
        b.value(Metric.ENGINE_SPEED, 1850, now);
        b.value(Metric.COOLANT, 88, now);
        b.value(Metric.BATTERY, 14.1, now);
        FaultCodes none = FaultCodes.of(reply(0x43, 0));
        b.faults(FaultCodes.of(reply(0x43, 2, 0x03, 0x01, 0x04, 0x20)), none, none);
        b.readiness(Readiness.of(reply(0x41, 0x01, 0x82, 0x07, 0x65, 0x04)));
        a.onConfigurationChanged(a.getResources().getConfiguration());
        return Stage.picture(a);
    }

    private static Reply reply(int... bytes) {
        byte[] data = new byte[bytes.length];
        for (int i = 0; i < data.length; i++) data[i] = (byte) bytes[i];
        return new Reply(Reply.Status.OK, Collections.singletonList(new Reply.Message(0, data)), false, Protocol.UNKNOWN);
    }
}
