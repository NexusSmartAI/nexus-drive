/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.util.TimeZone;

public class ClockTextTest {
    private static final TimeZone COLOMBO = TimeZone.getTimeZone("Asia/Colombo");
    private final ClockText clock = new ClockText();

    private static long at(String utc) {
        return Instant.parse(utc).toEpochMilli();
    }

    private String text(String utc, TimeZone zone) {
        clock.set(at(utc), zone);
        return new String(clock.text) + " " + clock.date;
    }

    @Test
    public void looksAsWanted() {
        assertEquals("10:08 2026-01-01, Thursday", text("2026-01-01T04:38:05Z", COLOMBO));
        assertEquals("10:08, 2026-01-01, Thursday", clock.spoken());
        assertEquals("the day of the place, and 24 hours", "00:00 2027-01-01, Friday", text("2026-12-31T18:30:00.999Z", COLOMBO));
        assertEquals("another time zone counts at once", "18:30 2026-12-31, Thursday",
                text("2026-12-31T18:30:00Z", TimeZone.getTimeZone("UTC")));
    }

    @Test
    public void withoutTheNameOfTheDayForASmallScreen() {
        text("2026-01-01T04:38:05Z", COLOMBO);
        assertEquals("2026-01-01", clock.shortDate);
    }

    @Test
    public void tellsANewMinute() {
        assertTrue(clock.set(at("2026-01-01T04:38:05Z"), COLOMBO));
        assertFalse(clock.set(at("2026-01-01T04:38:59.999Z"), COLOMBO));
        assertTrue(clock.set(at("2026-01-01T04:39:00Z"), COLOMBO));
        assertTrue("the clock was set back", clock.set(at("2026-01-01T03:39:00Z"), COLOMBO));
    }

    /** Also when every call comes late, the next second is met again. */
    @Test
    public void neverDrifts() {
        long now = at("2026-01-01T04:38:05.700Z");
        for (int i = 0; i < 1000; i++) {
            long next = now + ClockText.pause(now) + i % 40;
            assertEquals(Math.floorDiv(now, 1000L) + 1, Math.floorDiv(next, 1000L));
            now = next;
        }
        assertTrue(ClockText.pause(-1) > 0);
    }
}
