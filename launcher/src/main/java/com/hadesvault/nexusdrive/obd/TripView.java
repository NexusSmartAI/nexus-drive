/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetHost;

/**
 * What the card shows without an adapter: values of the present trip from GPS, and one small line that no adapter is
 * there. It asks for nothing.
 */
@SuppressLint("ViewConstructor")
final class TripView extends LinearLayout implements PositionSource.Listener {
    /** Outlives the card. */
    private static final TripMeter TRIP = new TripMeter();
    private static final int[] TITLES = {R.string.obd_trip_time, R.string.obd_trip_distance, R.string.obd_trip_average,
            R.string.obd_trip_direction};

    private final WidgetHost host;
    private final Core core;
    private final ValuesView values;
    private final String[] directions;
    private Cancel gps = Cancel.NONE;

    TripView(Context c, WidgetHost host, Palette palette) {
        super(c);
        this.host = host;
        core = host.core();
        directions = getResources().getStringArray(R.array.obd_directions);
        setOrientation(VERTICAL);
        values = new ValuesView(c, palette);
        values.titles(TITLES);
        addView(values, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        TextView line = Ui.text(c, palette.textDim, Ui.TEXT_MIN);
        line.setText(R.string.obd_no_adapter);
        line.setSingleLine(true);
        line.setGravity(Gravity.CENTER);
        line.setPadding(0, 0, 0, Ui.dp(c, Ui.GAP / 2f));
        addView(line, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        setContentDescription(c.getString(R.string.obd_no_adapter));
    }

    /** GPS runs for the speed on the same screen anyway. */
    void begin() {
        gps.cancel();
        gps = core.position().listen(host.guard(this));
        fill();
    }

    void end() {
        gps.cancel();
        gps = Cancel.NONE;
    }

    @Override
    public void onFix(Fix f) {
        TRIP.add(f.latitude, f.longitude, f.speed, f.bearing, f.accuracy, f.elapsedMs);
        fill();
    }

    @Override
    public void onState(PositionSource.State state) {
        // The values of the trip stay true while the position is missing.
    }

    private void fill() {
        Units u = Units.of(core.settings());
        double way = TRIP.metres();
        double fast = TRIP.average();
        int to = TRIP.direction();
        values.text(0, TripMeter.time(TRIP.minutes(Core.elapsed())), R.string.obd_unit_hours);
        values.text(1, (TRIP.gaps() ? "≥ " : "") + u.distance(way), u.distanceLabel(way));
        values.text(2, u.speed(fast), Double.isNaN(fast) ? 0 : u.speedLabel());
        values.text(3, to < 0 ? Units.DASH : directions[to], 0);
        values.fresh();
    }
}
