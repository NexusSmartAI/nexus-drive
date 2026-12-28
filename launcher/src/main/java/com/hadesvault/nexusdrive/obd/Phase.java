/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.R;

import java.util.Locale;

/** What the link is doing, with the sentence that tells it to the user. */
enum Phase {
    OFF(R.string.obd_phase_off),
    NO_ADAPTER(R.string.obd_phase_no_adapter),
    NO_PERMISSION(R.string.obd_phase_no_permission),
    BLUETOOTH_OFF(R.string.obd_phase_bluetooth_off),
    NOT_PAIRED(R.string.obd_phase_not_paired),
    /** Wi-Fi adapter, but the player is in no local network that has its address. */
    NO_LOCAL_NETWORK(R.string.obd_phase_no_local_network),
    CONNECTING(R.string.obd_phase_connecting),
    /** The last attempt failed or the line broke; the next one follows after a pause. */
    RETRY(R.string.obd_phase_retry),
    /** The adapter works but the car does not answer. */
    WAITING_CAR(R.string.obd_phase_waiting_car),
    CONNECTED(R.string.obd_phase_connected);

    final int textRes;

    Phase(int textRes) {
        this.textRes = textRes;
    }

    /** For diagnostics. */
    String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    boolean needsUser() {
        return this == NO_ADAPTER || this == NO_PERMISSION || this == BLUETOOTH_OFF || this == NOT_PAIRED
                || this == NO_LOCAL_NETWORK;
    }
}
