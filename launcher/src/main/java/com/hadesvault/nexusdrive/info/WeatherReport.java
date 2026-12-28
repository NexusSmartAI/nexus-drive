/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** A forecast for one place, checked and in metric units. Unknown numbers are NaN, an unknown code is -1. */
final class WeatherReport {
    static final int MAX_BYTES = 64 * 1024;
    static final int HOURS = 24;

    /** Server time of the current values, seconds UTC. */
    final long time;
    /** Seconds to add for the local time of the place. */
    final int offset;
    final float temperature;
    final float feelsLike;
    final float humidity;
    /** Metres per second. */
    final float wind;
    final int code;
    final boolean day;
    /** Start of each hour, seconds UTC, strictly rising. */
    final long[] hourTime;
    final float[] hourTemperature;
    /** Chance of rain in percent. */
    final float[] hourRain;
    final int[] hourCode;
    final boolean[] hourDay;

    private WeatherReport(Map<String, Object> root) throws IOException {
        Map<String, Object> now = Json.map(root.get("current"));
        time = seconds(now.get("time"));
        double shift = Json.number(root.get("utc_offset_seconds"));
        offset = Math.abs(shift) <= 14 * 3600 ? (int) shift : 0;
        temperature = range(now.get("temperature_2m"), -90, 70);
        feelsLike = range(now.get("apparent_temperature"), -120, 90);
        humidity = range(now.get("relative_humidity_2m"), 0, 100);
        wind = range(now.get("wind_speed_10m"), 0, 150);
        code = code(now.get("weather_code"));
        day = Json.number(now.get("is_day")) != 0;
        if (Float.isNaN(temperature)) throw new IOException("no temperature");

        Map<String, Object> hours = Json.map(root.get("hourly"));
        List<Object> times = Json.list(hours.get("time"));
        int n = Math.min(times.size(), HOURS);
        hourTime = new long[n];
        hourTemperature = new float[n];
        hourRain = new float[n];
        hourCode = new int[n];
        hourDay = new boolean[n];
        for (int i = 0; i < n; i++) {
            hourTime[i] = seconds(times.get(i));
            if (i > 0 && hourTime[i] <= hourTime[i - 1]) throw new IOException("hours not in order");
            hourTemperature[i] = range(item(hours, "temperature_2m", i), -90, 70);
            hourRain[i] = range(item(hours, "precipitation_probability", i), 0, 100);
            hourCode[i] = code(item(hours, "weather_code", i));
            hourDay[i] = Json.number(item(hours, "is_day", i)) != 0;
        }
    }

    static WeatherReport parse(byte[] body) throws IOException {
        if (body.length > MAX_BYTES) throw new IOException("too large");
        try {
            return new WeatherReport(Json.map(Json.parse(new String(body, StandardCharsets.UTF_8))));
        } catch (Json.BadJson e) {
            throw new IOException("bad reply", e);
        }
    }

    /** The place is rounded to 2 decimals, about one kilometre, before it leaves the player. */
    static String url(double latitude, double longitude) {
        return "https://api.open-meteo.com/v1/forecast?latitude=" + rounded(latitude)
                + "&longitude=" + rounded(longitude)
                + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,is_day,wind_speed_10m"
                + "&hourly=temperature_2m,precipitation_probability,weather_code,is_day"
                + "&forecast_hours=" + HOURS + "&wind_speed_unit=ms&timeformat=unixtime&timezone=auto";
    }

    static String rounded(double degrees) {
        String s = String.format(Locale.ROOT, "%.2f", degrees);
        return s.equals("-0.00") ? "0.00" : s;
    }

    private static Object item(Map<String, Object> hours, String name, int i) {
        List<Object> list = Json.list(hours.get(name));
        return i < list.size() ? list.get(i) : null;
    }

    private static long seconds(Object value) throws IOException {
        double v = Json.number(value);
        // 2020 to 2100
        if (!(v >= 1577836800d && v <= 4102444800d)) throw new IOException("bad time");
        return (long) v;
    }

    private static float range(Object value, double min, double max) {
        double v = Json.number(value);
        return v >= min && v <= max ? (float) v : Float.NaN;
    }

    private static int code(Object value) {
        double v = Json.number(value);
        return v >= 0 && v <= 99 ? (int) v : -1;
    }
}
