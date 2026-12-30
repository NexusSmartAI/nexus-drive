/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.core.Key;
import com.hadesvault.nexusdrive.core.Settings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The settings of this package. */
final class ObdKeys {
    static final Key<AdapterAddress.Kind> KIND = Key.choice("obd.adapter_kind", AdapterAddress.Kind.AUTO);
    /** AUTO: the device that has worked last, or "". */
    static final Key<String> FOUND = Key.text("obd.found", "", 17);
    /** Address of the paired device; empty until chosen. */
    static final Key<String> BLUETOOTH = Key.text("obd.bluetooth", "", 17);
    /** Most adapters with their own Wi-Fi use this address. */
    static final Key<String> WIFI = Key.text("obd.wifi", "192.168.0.10:35000", 21);
    /** Metric ids for the widget, one key for each place; an empty text leaves the place free. */
    static final List<Key<String>> SHOWN = Collections.unmodifiableList(Arrays.asList(
            Key.text("obd.value_1", Metric.ENGINE_SPEED.id, 30),
            Key.text("obd.value_2", Metric.COOLANT.id, 30),
            Key.text("obd.value_3", Metric.BATTERY.id, 30),
            Key.text("obd.value_4", Metric.LOAD.id, 30)));

    /** Whether the car that was connected last offers the charge of a hybrid battery. */
    static final Key<Boolean> HYBRID = Key.bool("obd.hybrid", false);

    private ObdKeys() {
    }

    /** Whether the user has named an adapter. Only then does the card speak of what is wrong with it. */
    static boolean named(Settings settings) {
        AdapterAddress.Kind k = settings.get(KIND);
        return k == AdapterAddress.Kind.BLUETOOTH || k == AdapterAddress.Kind.WIFI;
    }

    /** The chosen adapter, or null when none is chosen or its address is not allowed. */
    static AdapterAddress address(Settings settings) {
        switch (settings.get(KIND)) {
            case BLUETOOTH: return AdapterAddress.bluetooth(settings.get(BLUETOOTH));
            case WIFI: return AdapterAddress.wifi(settings.get(WIFI));
            default: return null;
        }
    }

    /** The values that can be picked for the widget. A hybrid value is left out until a car has offered it. */
    static List<Metric> choices(Settings settings) {
        List<Metric> out = new ArrayList<>(Arrays.asList(Metric.values()));
        if (!settings.get(HYBRID) && !shown(settings).contains(Metric.HYBRID_BATTERY)) {
            out.remove(Metric.HYBRID_BATTERY);
        }
        return out;
    }

    /** The values for the widget, without doubles. May be empty. */
    static List<Metric> shown(Settings settings) {
        List<Metric> out = new ArrayList<>();
        for (Key<String> key : SHOWN) {
            String id = settings.get(key);
            Metric m = Metric.byId(id);
            // An id this version does not know: fall back to the default of the place.
            if (m == null && !id.isEmpty()) m = Metric.byId(key.fallback);
            if (m != null && !out.contains(m)) out.add(m);
        }
        return out;
    }
}
