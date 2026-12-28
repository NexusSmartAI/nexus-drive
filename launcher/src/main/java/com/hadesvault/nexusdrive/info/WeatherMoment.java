/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * What a stored report says about this moment. An older report still holds the forecast for the present hour, which
 * is then shown instead of the old measurement. A report that says nothing about now gives its
 * old values, marked as old.
 */
final class WeatherMoment {
    private static final long MINUTE = 60000;
    /** Until this age the "current" values are shown as they are. */
    private static final long CURRENT_MS = 90 * MINUTE;
    /** A clock that was corrected by less than this does no harm. */
    private static final long CLOCK_SLACK_MS = 10 * MINUTE;

    final long ageMinutes;
    final float temperature;
    /** NaN when the values come from the hourly forecast, or are old. */
    final float feelsLike;
    final float humidity;
    final float wind;
    final int code;
    final boolean day;
    /** These are the values of the day of the report, not of now. */
    final boolean old;
    /** Index of the first hour after now; the number of hours when there is none. */
    final int nextHour;

    private WeatherMoment(WeatherReport r, long age, int hour, int next, boolean old) {
        this.old = old;
        ageMinutes = Math.max(0, age / MINUTE);
        nextHour = next;
        boolean current = hour < 0;
        temperature = current ? r.temperature : r.hourTemperature[hour];
        feelsLike = current && !old ? r.feelsLike : Float.NaN;
        humidity = current && !old ? r.humidity : Float.NaN;
        wind = current && !old ? r.wind : Float.NaN;
        code = current ? r.code : r.hourCode[hour];
        day = current ? r.day : r.hourDay[hour];
    }

    static WeatherMoment of(WeatherStored s, long nowWallMs, long nowElapsedMs) {
        if (s == null) return null;
        long age = s.age(nowWallMs, nowElapsedMs);
        if (age < -CLOCK_SLACK_MS) return null;
        WeatherReport r = s.report;
        // Counted from the server's time, so a wrong but steady clock of the player does not matter.
        long now = r.time + Math.max(0, age) / 1000;
        int next = 0;
        while (next < r.hourTime.length && r.hourTime[next] <= now) next++;
        if (age <= CURRENT_MS) return new WeatherMoment(r, age, -1, next, false);
        int hour = next - 1;
        if (hour < 0 || now - r.hourTime[hour] >= 3600 || Float.isNaN(r.hourTemperature[hour])) {
            return new WeatherMoment(r, age, -1, r.hourTime.length, true);
        }
        return new WeatherMoment(r, age, hour, next, false);
    }

    /** Hour of the day, 0 to 23, at the place of the report. */
    static int localHour(long utcSeconds, int offsetSeconds) {
        return (int) Math.floorMod(Math.floorDiv(utcSeconds + offsetSeconds, 3600L), 24L);
    }
}
