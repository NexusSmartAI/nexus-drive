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
import android.text.format.DateFormat;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetState;

import java.util.Locale;

/** Weather now and in the next hours, from Open-Meteo. */
final class WeatherWidget extends Panel {
    private WeatherFeed feed;
    private WeatherView view;
    private Cancel network = Cancel.NONE;

    @Override
    View content(Context c) {
        view = new WeatherView(c, palette);
        view.setOnClickListener(v -> {
            if (feed != null) feed.refresh();
        });
        // The page there has the links to Open-Meteo and to the licence.
        view.onCredit(() -> host.openSettings(InfoModule.WEATHER_SECTION));
        fill();
        return view;
    }

    @Override
    void start() {
        if (!core().settings().get(InfoKeys.WEATHER_ON)) {
            say(WidgetState.Status.NEEDS_SETUP, "switched_off", R.string.info_weather_off, R.string.info_set_up,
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
                say(WidgetState.Status.NEEDS_SETUP, "no_permission", R.string.info_weather_permission,
                        R.string.info_allow, () -> host.requestPermissions(
                                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION));
                break;
            case LOCATION_OFF:
                say(WidgetState.Status.NEEDS_SETUP, "location_off", R.string.info_location_off,
                        R.string.info_open_settings,
                        () -> host.start(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
                break;
            case NO_GPS:
                say(WidgetState.Status.ERROR, "no_gps", R.string.info_no_gps, 0, null);
                break;
            case POSITION:
                say(WidgetState.Status.WAITING, "position", R.string.info_weather_position, 0, null);
                break;
            case NETWORK:
                say(WidgetState.Status.WAITING, "no_network", R.string.info_weather_network, 0, null);
                break;
            case SERVER:
                say(WidgetState.Status.ERROR, "server", R.string.info_weather_failed, R.string.info_try_again,
                        this::retry);
                break;
            default:
                say(WidgetState.Status.WAITING, "loading", R.string.info_weather_loading, 0, null);
        }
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
        WeatherReport r = f.stored().report;
        WeatherKind kind = WeatherKind.of(m.code);

        String wind = c.getString(R.string.info_wind, units.speed(m.wind), c.getString(units.speedLabel()));
        String humidity = c.getString(R.string.info_humidity, Units.number(m.humidity, 0));
        String[] details = Float.isNaN(m.feelsLike) ? new String[0]
                : new String[]{c.getString(R.string.info_feels, degrees(units, m.feelsLike)), wind, humidity};

        WeatherView.Hour[] hours = new WeatherView.Hour[Math.max(0, r.hourTime.length - m.nextHour)];
        boolean wide = DateFormat.is24HourFormat(c);
        for (int i = 0; i < hours.length; i++) {
            int h = m.nextHour + i;
            hours[i] = new WeatherView.Hour(hour(WeatherMoment.localHour(r.hourTime[h], r.offset), wide),
                    WeatherKind.of(r.hourCode[h]).icon(r.hourDay[h]), degrees(units, r.hourTemperature[h]),
                    Float.isNaN(r.hourRain[h]) ? "" : Units.number(r.hourRain[h], 0) + "%");
        }
        String age = age(c.getResources(), m.ageMinutes);
        view.set(kind.icon(m.day), degrees(units, m.temperature), c.getString(kind.text), details, hours,
                c.getString(R.string.info_weather_credit), age, c.getString(R.string.info_weather_footer, age),
                c.getString(R.string.info_weather_footer_short, age), m.old);
    }

    private static String degrees(Units units, float celsius) {
        return Float.isNaN(celsius) ? Units.DASH : units.temperature(celsius) + "\u00B0";
    }

    static String hour(int hour, boolean wide) {
        if (wide) return String.format(Locale.ROOT, "%02d:00", hour);
        int h = hour % 12 == 0 ? 12 : hour % 12;
        return h + (hour < 12 ? " AM" : " PM");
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
