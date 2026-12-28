/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import java.nio.charset.StandardCharsets;

/** Replies in the shape of the Open-Meteo documentation, with made-up numbers. */
final class WeatherSamples {
    /** 2026-01-01 06:15 UTC. */
    static final long TIME = 1767248100L;

    private WeatherSamples() {
    }

    static byte[] body(int hours) {
        long first = TIME - TIME % 3600;
        StringBuilder t = new StringBuilder();
        StringBuilder v = new StringBuilder();
        StringBuilder p = new StringBuilder();
        StringBuilder k = new StringBuilder();
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < hours; i++) {
            String comma = i == 0 ? "" : ",";
            t.append(comma).append(first + i * 3600L);
            v.append(comma).append(20 + i).append(".5");
            p.append(comma).append(i == 1 ? "null" : "" + i);
            k.append(comma).append(61);
            d.append(comma).append(i % 2);
        }
        return bytes("{\"latitude\":6.9,\"utc_offset_seconds\":19800,\"timezone\":\"Asia\\/Colombo\","
                + "\"current_units\":{\"time\":\"unixtime\"},"
                + "\"current\":{\"time\":" + TIME + ",\"interval\":900,\"temperature_2m\":29.4,"
                + "\"apparent_temperature\":33.1,\"relative_humidity_2m\":78,\"weather_code\":2,\"is_day\":1,"
                + "\"wind_speed_10m\":3.2},\"hourly\":{\"time\":[" + t + "],\"temperature_2m\":[" + v
                + "],\"precipitation_probability\":[" + p + "],\"weather_code\":[" + k + "],\"is_day\":[" + d + "]}}");
    }

    static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
