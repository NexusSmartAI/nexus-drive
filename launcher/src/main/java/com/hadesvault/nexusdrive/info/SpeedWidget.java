/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetState;
import com.hadesvault.radar.client.RadarContract;

/**
 * Speed and direction from GPS, and the side of a warning of Radar. A dash whenever the last fix is not fresh. What is
 * missing stands inside the ring, so that the ring and a warning on it are always there.
 */
final class SpeedWidget extends Panel implements PositionSource.Listener {
    /** Where the light has gone all the way: 160 km/h or 100 mph. */
    private static final double FULL_KMH = 160;
    private static final double FULL_MPH = 100;

    private SpeedView view;
    private Units units;
    private final Heading heading = new Heading();
    private Cancel gps = Cancel.NONE;
    private Cancel news = Cancel.NONE;
    private PositionSource.State missing;

    @Override
    View content(Context c) {
        view = new SpeedView(c, palette, host::still);
        warn();
        update();
        return view;
    }

    @Override
    void start() {
        units = Units.of(core().settings());
        news = core().radarNews().listen(host.guard(this::warn));
        Cancel listening = core().position().listen(host.guard(this));
        // The first answer comes at once; when it failed, this widget has been hidden already.
        if (visible) gps = listening;
        else listening.cancel();
        warn();
    }

    @Override
    void stop() {
        gps.cancel();
        gps = Cancel.NONE;
        news.cancel();
        news = Cancel.NONE;
    }

    @Override
    public void onFix(Fix fix) {
        heading.add(fix);
        update();
    }

    @Override
    public void onState(PositionSource.State state) {
        missing = null;
        switch (state) {
            case NO_RECEIVER:
                missing = state;
                live(WidgetState.Status.ERROR, "no_gps");
                break;
            case NO_PERMISSION:
                missing = state;
                live(WidgetState.Status.NEEDS_SETUP, "no_permission");
                break;
            case SWITCHED_OFF:
                missing = state;
                live(WidgetState.Status.NEEDS_SETUP, "location_off");
                break;
            case FIXED:
                live(WidgetState.Status.OK, "");
                break;
            default:
                live(WidgetState.Status.WAITING, "searching");
        }
        update();
    }

    private void askPermission() {
        // Android 12 and later want both names in one question.
        host.requestPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void openLocation() {
        host.start(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private void warn() {
        if (view == null) return;
        RadarNews n = core().radarNews();
        view.warn(n.level() >= RadarContract.LEVEL_WARNING, n.side(), n.level() >= RadarContract.LEVEL_DANGER);
    }

    private void update() {
        if (view == null || units == null) return;
        if (missing != null) {
            tellMissing();
            return;
        }
        Fix fix = core().position().last();
        // The age is checked here again: a stale speed must never be on the screen.
        boolean fresh = visible && fix != null && fix.isFresh(Core.elapsed());
        float v = fresh ? fix.speed : Float.NaN;
        int step = fresh ? heading.step() : Heading.UNKNOWN;
        Context c = host.context();
        String number = units.speed(v);
        String unit = c.getString(units.speedLabel());
        String spoken = !fresh ? c.getString(R.string.info_searching)
                : step < 0 ? c.getString(R.string.frame_speed_spoken, number, unit)
                : c.getString(R.string.frame_heading_spoken, number, unit,
                        c.getResources().getStringArray(R.array.obd_directions)[step]);
        view.set(number, unit, part(units.speedValue(v)), step, spoken);
    }

    /** NaN stays NaN. */
    private float part(double shown) {
        boolean miles = core().settings().get(CoreKeys.SPEED_UNIT) == Units.Speed.MPH;
        return (float) (shown / (miles ? FULL_MPH : FULL_KMH));
    }

    private void tellMissing() {
        Context c = host.context();
        switch (missing) {
            case NO_RECEIVER:
                view.words(lines(R.array.frame_speed_no_gps), c.getString(R.string.info_no_gps), null);
                break;
            case NO_PERMISSION:
                view.words(lines(R.array.frame_speed_permission), c.getString(R.string.frame_action_spoken,
                        c.getString(R.string.info_speed_permission), c.getString(R.string.info_allow)), this::askPermission);
                break;
            default:
                view.words(lines(R.array.frame_speed_off), c.getString(R.string.frame_action_spoken,
                        c.getString(R.string.info_location_off), c.getString(R.string.info_open_settings)), this::openLocation);
        }
    }

    private String[] lines(int array) {
        return host.context().getResources().getStringArray(array);
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }
}
