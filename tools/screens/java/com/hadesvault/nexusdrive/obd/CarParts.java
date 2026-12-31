/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.content.Context;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Units;

import java.util.Arrays;
import java.util.function.Consumer;

import screens.Stage;

/** The card of the car with values given by hand. */
public final class CarParts {
    private static final Units UNITS = new Units(Units.Speed.KMH, Units.Temperature.CELSIUS);

    private CarParts() {
    }

    public static void trip(View home, long minutes, double metres, double kmh) {
        Stage.find(home, TripView.class).show(UNITS, minutes, metres, false, kmh / 3.6);
    }

    /** @param values NaN for one that the car does not report */
    public static View values(Context c, Palette p, Consumer<Still> still, String[] ids, double... values) {
        Metric[] m = new Metric[ids.length];
        for (int i = 0; i < m.length; i++) m[i] = Metric.byId(ids[i]);
        ValuesView v = new ValuesView(c, p, still);
        v.metrics(Arrays.asList(m));
        for (int i = 0; i < m.length; i++) v.show(i, values[i], UNITS);
        return v;
    }
}
