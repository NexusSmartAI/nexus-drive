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
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetState;

/** Speed from GPS. A dash whenever the last fix is not fresh. */
final class SpeedWidget extends Panel implements PositionSource.Listener {
    /** Where the bar is full: 140 km/h. */
    private static final float FULL = 140 / 3.6f;

    private SpeedView view;
    private Units units;
    private Cancel gps = Cancel.NONE;

    @Override
    View content(Context c) {
        view = new SpeedView(c, palette);
        update();
        return view;
    }

    @Override
    void start() {
        units = Units.of(core().settings());
        Cancel listening = core().position().listen(host.guard(this));
        // The first answer comes at once; when it failed, this widget has been hidden already.
        if (visible) gps = listening;
        else listening.cancel();
    }

    @Override
    void stop() {
        gps.cancel();
        gps = Cancel.NONE;
    }

    @Override
    public void onFix(Fix fix) {
        update();
    }

    @Override
    public void onState(PositionSource.State state) {
        switch (state) {
            case NO_RECEIVER:
                say(WidgetState.Status.ERROR, "no_gps", R.string.info_no_gps, 0, null);
                return;
            case NO_PERMISSION:
                say(WidgetState.Status.NEEDS_SETUP, "no_permission", R.string.info_speed_permission,
                        R.string.info_allow, this::askPermission);
                return;
            case SWITCHED_OFF:
                say(WidgetState.Status.NEEDS_SETUP, "location_off", R.string.info_location_off,
                        R.string.info_open_settings,
                        () -> host.start(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
                return;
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

    private void update() {
        if (view == null || units == null) return;
        Fix fix = core().position().last();
        // The age is checked here again: a stale speed must never be on the screen.
        boolean fresh = visible && fix != null && fix.isFresh(Core.elapsed());
        float v = fresh ? fix.speed : Float.NaN;
        Context c = host.context();
        view.set(units.speed(v), c.getString(fresh ? units.speedLabel() : R.string.info_searching),
                Float.isNaN(v) ? 0 : v / FULL);
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }
}
