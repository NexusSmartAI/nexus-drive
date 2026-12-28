/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.StatusBoard;

/** The GPS receiver behind PositionHub. Positions stay in memory and are never written anywhere. */
final class GpsSource implements PositionSource {
    private static final long INTERVAL_MS = 1000;
    private static final long THEME_MS = 60000;

    private final Registry registry;
    private PositionHub hub;
    private long themeAt = Long.MIN_VALUE;

    GpsSource(Registry registry) {
        this.registry = registry;
    }

    @Override
    public Cancel listen(Listener listener) {
        return hub().listen(listener);
    }

    @Override
    public Fix last() {
        return hub().last();
    }

    @Override
    public State state() {
        return hub().state();
    }

    @Override
    public void permissionChanged() {
        hub().permissionChanged();
    }

    static boolean permitted(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    void collect(DiagnosticsSource.Out out) {
        PositionHub h = hub();
        out.code("gps_state", h.state().name().toLowerCase(java.util.Locale.ROOT));
        out.flag("gps_running", h.running());
        out.number("gps_listeners", h.listeners());
        out.number("gps_fixes", h.accepted());
        out.number("gps_rejected", h.rejected());
    }

    /** Made on first use: a context is not there yet when the module registers. */
    private PositionHub hub() {
        if (hub == null) {
            Core core = registry.core();
            hub = new PositionHub(new Gps(core), s -> core.status().set(StatusBoard.Light.GPS, light(s)),
                    fix -> tellTheme(core, fix));
        }
        return hub;
    }

    private void tellTheme(Core core, Fix fix) {
        if (themeAt != Long.MIN_VALUE && fix.elapsedMs - themeAt < THEME_MS) return;
        themeAt = fix.elapsedMs;
        core.theme().setPosition(fix.latitude, fix.longitude, fix.utcMs, fix.elapsedMs);
    }

    private static StatusBoard.Level light(State s) {
        switch (s) {
            case FIXED:
                return StatusBoard.Level.ON;
            case SEARCHING:
                return StatusBoard.Level.WAITING;
            default:
                return StatusBoard.Level.OFF;
        }
    }

    private final class Gps implements PositionHub.Receiver, LocationListener {
        private final Core core;
        private final LocationManager manager;
        private boolean startReported;

        Gps(Core core) {
            this.core = core;
            this.manager = (LocationManager) core.app().getSystemService(Context.LOCATION_SERVICE);
        }

        @Override
        public boolean present() {
            if (manager == null) return false;
            try {
                return manager.getAllProviders().contains(LocationManager.GPS_PROVIDER);
            } catch (RuntimeException e) {
                // Unknown: then start() finds out.
                return true;
            }
        }

        @Override
        public boolean permitted() {
            return GpsSource.permitted(core.app());
        }

        @Override
        public boolean switchedOn() {
            try {
                return manager != null && manager.isProviderEnabled(LocationManager.GPS_PROVIDER);
            } catch (RuntimeException e) {
                return false;
            }
        }

        @Override
        public boolean start() {
            if (manager == null) return false;
            try {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, INTERVAL_MS, 0, this,
                        Looper.getMainLooper());
                return true;
            } catch (RuntimeException e) {
                // For example the permission went away a moment ago. Each return to home tries again, so note it only
                // once: repeated notes would push real crashes out of the diagnostics.
                if (!startReported) core.report("gps_start", e);
                startReported = true;
                return false;
            }
        }

        @Override
        public void stop() {
            try {
                manager.removeUpdates(this);
            } catch (RuntimeException e) {
                core.report("gps_stop", e);
            }
        }

        @Override
        public long now() {
            return Core.elapsed();
        }

        @Override
        public Cancel later(long delayMs, Runnable r) {
            return core.exec().later(delayMs, r);
        }

        @Override
        public void fault(RuntimeException e) {
            core.report("position_listener", e);
        }

        @Override
        public void idle() {
            core.status().set(StatusBoard.Light.GPS, StatusBoard.Level.OFF);
        }

        @Override
        public void onLocationChanged(Location l) {
            if (l == null) return;
            hub.raw(l.getLatitude(), l.getLongitude(), l.hasSpeed() ? l.getSpeed() : Float.NaN,
                    l.hasBearing() ? l.getBearing() : Float.NaN, l.hasAccuracy() ? l.getAccuracy() : Float.NaN,
                    l.getElapsedRealtimeNanos() / 1000000L, l.getTime());
        }

        // Android 9 calls these three without a default body, so they must exist.
        @Override
        @Deprecated
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }

        @Override
        public void onProviderEnabled(String provider) {
            hub.switched(true);
        }

        @Override
        public void onProviderDisabled(String provider) {
            hub.switched(false);
        }
    }
}
