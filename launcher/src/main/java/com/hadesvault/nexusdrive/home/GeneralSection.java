/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Row;
import com.hadesvault.nexusdrive.core.RowHost;
import com.hadesvault.nexusdrive.core.Units;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Units, the driver's side, and the ways to Android's settings and the other home app. */
final class GeneralSection extends HomeSection {
    GeneralSection() {
        super("general", R.string.home_section_general, R.drawable.home_car, 0);
    }

    @Override
    public List<Row> rows(RowHost host) {
        Activity a = host.activity();
        boolean isHome = HomeApps.isDefault(a);
        List<Row> rows = new ArrayList<>();
        // Only while something is left to do; nothing on the home screen asks for it.
        if (SetUp.chain(host.core()).open(SetUp.missing(a))) {
            rows.add(Row.action(a.getString(R.string.home_set_up), a.getString(R.string.home_set_up_text),
                    () -> SetUp.openAgain(a, host.core())));
        }
        rows.addAll(Arrays.asList(
                Row.choice(a.getString(R.string.home_speed_unit), "", CoreKeys.SPEED_UNIT,
                        Arrays.asList(Units.Speed.KMH, Units.Speed.MPH),
                        Arrays.asList(a.getString(R.string.core_unit_kmh), a.getString(R.string.core_unit_mph))),
                Row.choice(a.getString(R.string.home_temperature_unit), "", CoreKeys.TEMPERATURE_UNIT,
                        Arrays.asList(Units.Temperature.CELSIUS, Units.Temperature.FAHRENHEIT),
                        Arrays.asList(a.getString(R.string.core_unit_celsius),
                                a.getString(R.string.core_unit_fahrenheit))),
                Row.choice(a.getString(R.string.home_driver_side), a.getString(R.string.home_driver_side_text),
                        HomeKeys.DRIVER_SIDE, Arrays.asList(HomeKeys.Side.values()),
                        Arrays.asList(a.getString(R.string.home_side_auto), a.getString(R.string.home_side_left), a.getString(R.string.home_side_right))),
                Row.action(a.getString(R.string.home_default_home), a.getString(isHome
                        ? R.string.home_default_home_yes : R.string.home_default_home_no),
                        () -> HomeApps.openHomeChoice(a)),
                Row.action(a.getString(R.string.home_android_settings), "", () -> HomeApps.openAndroidSettings(a)),
                Row.action(a.getString(R.string.home_factory_home), a.getString(R.string.home_factory_home_text),
                        () -> HomeApps.openFactoryHome(a, host.core().theme().palette()))));
        return rows;
    }
}
