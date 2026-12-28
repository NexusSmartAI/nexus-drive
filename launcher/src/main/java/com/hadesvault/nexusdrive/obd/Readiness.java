/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.R;

import java.util.ArrayList;
import java.util.List;

/** Warning lamp, count of codes, and which self-tests of the exhaust system are done (PID 01). */
final class Readiness {
    /** One self-test that this car has. */
    static final class Monitor {
        final int titleRes;
        final boolean complete;

        Monitor(int titleRes, boolean complete) {
            this.titleRes = titleRes;
            this.complete = complete;
        }
    }

    private static final int[] ALWAYS = {R.string.obd_r_misfire, R.string.obd_r_fuel, R.string.obd_r_components};
    /** Bits 0 to 7; 0 stands for a reserved bit. */
    private static final int[] PETROL = {R.string.obd_r_catalyst, R.string.obd_r_heated_catalyst, R.string.obd_r_evap,
            R.string.obd_r_secondary_air, R.string.obd_r_particle_filter, R.string.obd_r_oxygen,
            R.string.obd_r_oxygen_heater, R.string.obd_r_egr};
    private static final int[] DIESEL = {R.string.obd_r_nmhc, R.string.obd_r_nox, 0, R.string.obd_r_boost, 0,
            R.string.obd_r_exhaust_sensor, R.string.obd_r_particle_filter, R.string.obd_r_egr};

    final boolean lampOn;
    final int codeCount;
    final List<Monitor> monitors;

    private Readiness(boolean lampOn, int codeCount, List<Monitor> monitors) {
        this.lampOn = lampOn;
        this.codeCount = codeCount;
        this.monitors = monitors;
    }

    /** Joins the answers of all control units: a test is complete only when no unit is still waiting for it. */
    static Readiness of(Reply reply) {
        boolean lamp = false;
        int count = 0;
        int[] has = new int[3];
        int[] waits = new int[3];
        boolean any = false;
        for (Reply.Message m : reply.messages) {
            if (m.length() < 6 || m.at(1) != 0x01) continue;
            any = true;
            lamp |= (m.at(2) & 0x80) != 0;
            count += m.at(2) & 0x7F;
            int b = m.at(3);
            has[0] |= b & 7;
            waits[0] |= b >> 4 & b & 7;
            // Petrol and diesel units name their bits differently.
            int type = (b & 8) == 0 ? 1 : 2;
            has[type] |= m.at(4);
            waits[type] |= m.at(5) & m.at(4);
        }
        if (!any) return null;
        List<Monitor> list = new ArrayList<>();
        collect(list, ALWAYS, has[0], waits[0]);
        collect(list, PETROL, has[1], waits[1]);
        collect(list, DIESEL, has[2], waits[2]);
        return new Readiness(lamp, count, list);
    }

    private static void collect(List<Monitor> out, int[] names, int has, int waits) {
        for (int i = 0; i < names.length; i++) {
            if (names[i] != 0 && (has >> i & 1) != 0) out.add(new Monitor(names[i], (waits >> i & 1) == 0));
        }
    }
}
