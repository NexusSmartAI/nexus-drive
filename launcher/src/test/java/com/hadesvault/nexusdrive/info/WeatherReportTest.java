/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class WeatherReportTest {
    private static final long H = 3600000L;

    private static WeatherReport report() throws IOException {
        return WeatherReport.parse(WeatherSamples.body(24));
    }

    @Test
    public void readsAReply() throws IOException {
        WeatherReport r = report();
        assertEquals(29.4f, r.temperature, 0);
        assertEquals(33.1f, r.feelsLike, 0);
        assertEquals(3.2f, r.wind, 0);
        assertEquals(2, r.code);
        assertTrue(r.day);
        assertEquals(24, r.hourTime.length);
        assertEquals(21.5f, r.hourTemperature[1], 0);
        assertTrue("null is unknown, not 0", Float.isNaN(r.hourRain[1]));
        assertEquals(2f, r.hourRain[2], 0);
        assertFalse(r.hourDay[0]);
        assertEquals(11, WeatherMoment.localHour(r.time, r.offset));
        assertEquals(24, WeatherReport.parse(WeatherSamples.body(200)).hourTime.length);
    }

    @Test
    public void missingAndWrongValuesAreUnknown() throws IOException {
        WeatherReport r = WeatherReport.parse(WeatherSamples.bytes("{\"current\":{\"time\":" + WeatherSamples.TIME
                + ",\"temperature_2m\":1,\"wind_speed_10m\":\"x\",\"apparent_temperature\":900},"
                + "\"hourly\":{\"time\":[" + WeatherSamples.TIME + "],\"temperature_2m\":[]}}"));
        assertTrue(Float.isNaN(r.wind));
        assertTrue(Float.isNaN(r.feelsLike));
        assertEquals(-1, r.code);
        assertTrue(Float.isNaN(r.hourTemperature[0]));
        assertEquals(WeatherKind.UNKNOWN, WeatherKind.of(r.code));
    }

    @Test
    public void refusesDamage() {
        String good = new String(WeatherSamples.body(3), StandardCharsets.UTF_8);
        String[] bad = {"", "[]", "null", "{}", "{\"error\":true}", good.substring(0, good.length() - 5), good + "x",
                good.replace("29.4", "null"), good.replace("" + WeatherSamples.TIME, "12"),
                good.replace("[" + (WeatherSamples.TIME - 900), "[" + (WeatherSamples.TIME + 90000))};
        for (String s : bad) {
            try {
                WeatherReport.parse(WeatherSamples.bytes(s));
                fail(s);
            } catch (IOException expected) {
                // This is the wanted answer to every damaged reply.
            }
        }
    }

    @Test
    public void addressIsRounded() {
        String url = WeatherReport.url(6.927079, 79.861244);
        assertTrue(url.contains("latitude=6.93&longitude=79.86&"));
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"));
        assertEquals("0.00", WeatherReport.rounded(-0.001));
        assertEquals("-33.87", WeatherReport.rounded(-33.8688));
    }

    @Test
    public void cacheRoundTrip() throws IOException {
        WeatherStored s = new WeatherStored(123456, 99, 6.927079, 79.861244, WeatherSamples.body(24));
        WeatherStored back = WeatherStored.decode(s.encode());
        assertEquals(123456, back.wallMs);
        assertEquals(-1, back.elapsedMs);
        assertEquals(6.93, back.latitude, 0);
        assertEquals(79.86, back.longitude, 0);
        assertEquals(29.4f, back.report.temperature, 0);
        for (int cut : new int[]{0, 5, 20, 60}) {
            try {
                WeatherStored.decode(Arrays.copyOf(s.encode(), cut));
                fail("cut at " + cut);
            } catch (IOException expected) {
                // A damaged cache is refused.
            }
        }
    }

    @Test
    public void momentFollowsTheAge() throws IOException {
        WeatherStored s = new WeatherStored(1000 * H, -1, 6.9, 79.9, WeatherSamples.body(24));
        WeatherMoment now = WeatherMoment.of(s, 1000 * H + 20 * 60000, 0);
        assertEquals(29.4f, now.temperature, 0);
        assertEquals(20, now.ageMinutes);
        assertEquals(1, now.nextHour);

        WeatherMoment later = WeatherMoment.of(s, 1005 * H, 0);
        assertEquals("the forecast for this hour", 25.5f, later.temperature, 0);
        assertTrue(Float.isNaN(later.feelsLike));
        assertEquals(6, later.nextHour);

        assertFalse(later.old);

        WeatherMoment old = WeatherMoment.of(s, 1072 * H, 0);
        assertTrue("shown, but marked", old.old);
        assertEquals(29.4f, old.temperature, 0);
        assertTrue(Float.isNaN(old.feelsLike));
        assertEquals(72 * 60, old.ageMinutes);
        assertEquals("no hours of the past", s.report.hourTime.length, old.nextHour);
        assertNull("clock set back", WeatherMoment.of(s, 900 * H, 0));
        assertEquals(0, WeatherMoment.of(s, 1000 * H - 60000, 0).ageMinutes);
        assertNull(WeatherMoment.of(null, 0, 0));
    }

    @Test
    public void hoursAsText() {
        assertEquals("00:00", WeatherWidget.hour(0, true));
        assertEquals("12 AM", WeatherWidget.hour(0, false));
        assertEquals("12 PM", WeatherWidget.hour(12, false));
        assertEquals("11 PM", WeatherWidget.hour(23, false));
        assertEquals(23, WeatherMoment.localHour(1800, -5400));
    }

    @Test
    public void kinds() {
        assertEquals(WeatherKind.CLEAR, WeatherKind.of(0));
        assertEquals(WeatherKind.THUNDER, WeatherKind.of(97));
        assertEquals(WeatherKind.HEAVY_RAIN, WeatherKind.of(82));
        assertEquals(WeatherKind.UNKNOWN, WeatherKind.of(42));
    }
}
