/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.provider.Settings;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetState;

/** The weather of now, from Open-Meteo. A tap opens its settings, with the links to the source and to the licence. */
final class WeatherWidget extends Panel {
    /** From this age on the card says how old it is. */
    private static final int OLD_MINUTES = 60;
    /** Of the credit, in sp. */
    private static final int LEAST_CREDIT = 15;

    private WeatherFeed feed;
    private WeatherView view;
    /** What stands in the picture behind the screen now; null for only the tile. */
    private WeatherArt art;
    private Cancel network = Cancel.NONE;

    @Override
    View content(Context c) {
        view = new WeatherView(c, palette);
        view.setOnClickListener(v -> host.openSettings(InfoModule.WEATHER_SECTION));
        art = null;
        fill();
        return view;
    }

    @Override
    void start() {
        if (!core().settings().get(InfoKeys.WEATHER_ON)) {
            tell(WidgetState.Status.NEEDS_SETUP, "switched_off", R.string.frame_weather_off, R.string.info_set_up,
                    () -> host.openSettings(InfoModule.WEATHER_SECTION));
            return;
        }
        feed = WeatherService.get(core()).feed;
        feed.start(host.guard(this::update));
        network.cancel();
        network = core().internet().listen(came -> {
            if (came && feed != null) feed.networkCame();
        });
        update();
    }

    @Override
    void stop() {
        network.cancel();
        network = Cancel.NONE;
        if (feed != null) feed.stop();
        feed = null;
    }

    private void update() {
        if (feed == null) return;
        WeatherMoment moment = feed.moment();
        if (moment != null) {
            String code = moment.old ? "old_report" : feed.failures() > 0 ? "refresh_failed" : "";
            if (!live(WidgetState.Status.OK, code)) fill();
            return;
        }
        switch (feed.need()) {
            case PERMISSION:
                tell(WidgetState.Status.NEEDS_SETUP, "no_permission", R.string.frame_weather_permission,
                        R.string.info_allow, () -> host.requestPermissions(
                                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));
                break;
            case LOCATION_OFF:
                tell(WidgetState.Status.NEEDS_SETUP, "location_off", R.string.frame_location_off,
                        R.string.frame_settings,
                        () -> host.start(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
                break;
            case NO_GPS:
                tell(WidgetState.Status.ERROR, "no_gps", R.string.frame_no_gps, 0, null);
                break;
            case POSITION:
                tell(WidgetState.Status.WAITING, "position", R.string.frame_weather_position, 0, null);
                break;
            case NETWORK:
                tell(WidgetState.Status.WAITING, "no_network", R.string.frame_weather_network, 0, null);
                break;
            case SERVER:
                tell(WidgetState.Status.ERROR, "server", R.string.frame_weather_failed, R.string.info_try_again,
                        this::retry);
                break;
            default:
                tell(WidgetState.Status.WAITING, "loading", R.string.frame_weather_loading, 0, null);
        }
    }

    private void tell(WidgetState.Status status, String code, int text, int button, Runnable onTap) {
        if (art != null) host.still(null);
        art = null;
        say(status, code, text, button, onTap);
    }

    private void retry() {
        if (feed != null) feed.refresh();
    }

    private void fill() {
        WeatherFeed f = feed != null ? feed : WeatherService.get(core()).feed;
        WeatherMoment m = f.moment();
        if (m == null || view == null) return;
        Context c = host.context();
        Units units = Units.of(core().settings());
        WeatherKind kind = WeatherKind.of(m.code);
        String temperature = degrees(units, m.temperature);
        String credit = c.getString(R.string.frame_weather_credit);
        boolean old = m.ageMinutes >= OLD_MINUTES;
        WeatherArt now = new WeatherArt(kind, m.day, old, credit, Ui.sp(c, LEAST_CREDIT));
        // Only a new sky is worth a new picture.
        if (!now.equals(art)) host.still(now);
        art = now;
        view.set(temperature, old ? shortAge(c.getResources(), m.ageMinutes) : "", c.getString(R.string.frame_weather_spoken,
                temperature, c.getString(kind.text), c.getString(R.string.info_weather_credit), age(c.getResources(), m.ageMinutes)));
    }

    private static String degrees(Units units, float celsius) {
        return Float.isNaN(celsius) ? Units.DASH : units.temperature(celsius) + "\u00B0";
    }

    private static String shortAge(Resources r, long minutes) {
        long hours = minutes / 60;
        return hours < 48 ? r.getString(R.string.frame_weather_age_hours, hours)
                : r.getString(R.string.frame_weather_age_days, hours / 24);
    }

    private static String age(Resources r, long minutes) {
        if (minutes < 1) return r.getString(R.string.info_age_now);
        if (minutes < 60) return r.getString(R.string.info_age_minutes, minutes);
        long hours = minutes / 60;
        return hours < 48 ? r.getString(R.string.info_age_hours, hours)
                : r.getString(R.string.info_age_days, hours / 24);
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }
}
