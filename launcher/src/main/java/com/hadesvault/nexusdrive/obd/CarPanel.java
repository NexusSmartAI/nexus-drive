/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;

import java.util.Arrays;

/** Warning lamp, self-tests and, only after a tap, the vehicle number. */
final class CarPanel extends ListPanel {
    private Object[] drawn;
    /** The number is on the screen or on its way there. */
    private boolean numberWanted;

    CarPanel(Activity activity, Core core, Palette palette) {
        super(activity, core, palette);
    }

    @Override
    public void show() {
        link().request(LinkRunner.Task.READINESS);
    }

    @Override
    public void hide() {
        numberWanted = false;
        link().cancel(LinkRunner.Task.VEHICLE_ID);
        link().board().forgetVehicleId();
        drawn = null;
    }

    @Override
    public void refresh() {
        LinkBoard board = link().board();
        boolean reading = link().waiting(LinkRunner.Task.READINESS);
        boolean fetching = link().waiting(LinkRunner.Task.VEHICLE_ID);
        if (!numberWanted && board.vehicleIdAsked()) board.forgetVehicleId();
        Object[] now = {board.phase(), reading, fetching, numberWanted, board.readiness(), board.vehicleId(),
                board.vehicleIdAsked()};
        if (drawn != null && Arrays.equals(drawn, now)) return;
        drawn = now;
        list.removeAllViews();
        int later = board.phase() == Phase.CONNECTED ? R.string.obd_reading : R.string.obd_reads_later;

        heading(string(R.string.obd_vin));
        if (!numberWanted) {
            line(string(R.string.obd_vin_hidden));
            button(string(R.string.obd_vin_show), false, () -> {
                numberWanted = true;
                link().request(LinkRunner.Task.VEHICLE_ID);
                refresh();
            });
        } else {
            if (board.vehicleId() != null) entry(board.vehicleId(), string(R.string.obd_vin_note), palette.text);
            else line(string(board.vehicleIdAsked() && !fetching ? R.string.obd_vin_none : later));
            button(string(R.string.obd_vin_hide), false, () -> {
                numberWanted = false;
                link().cancel(LinkRunner.Task.VEHICLE_ID);
                refresh();
            });
        }

        heading(string(R.string.obd_readiness));
        Readiness r = board.readiness();
        if (r == null) {
            line(string(reading || !board.readinessAsked() ? later : R.string.obd_readiness_none));
        } else {
            entry(string(r.lampOn ? R.string.obd_lamp_on : R.string.obd_lamp_off),
                    activity.getResources().getQuantityString(R.plurals.obd_code_count, r.codeCount, r.codeCount),
                    r.lampOn ? palette.warning : palette.good);
            line(string(R.string.obd_readiness_note));
            for (Readiness.Monitor m : r.monitors) {
                entry(string(m.titleRes), string(m.complete ? R.string.obd_test_done : R.string.obd_test_open),
                        palette.text);
            }
        }
        if (!reading) {
            button(string(R.string.obd_read_again), false, () -> {
                link().request(LinkRunner.Task.READINESS);
                refresh();
            });
        }
    }
}
