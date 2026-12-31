/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class WithoutAdapterTest {
    @Test
    public void onlyUsualNamesAreTried() {
        for (String s : new String[]{"OBDII", "OBD2", "ELM327 v1.5", "V-LINK", "Android-Vlink", "VEEPEAK", "Vgate iCar",
                "v link"}) assertTrue(s, AdapterSearch.usual(s));
        for (String s : new String[]{"", "Pixel 8", "Galaxy Buds", "Car Audio", "Keyboard"}) {
            assertFalse(s, AdapterSearch.usual(s));
        }
        assertEquals(Arrays.asList("3", "1"), AdapterSearch.likely(Arrays.asList("1", "2", "3"),
                Arrays.asList("OBDII", "Phone", "V-LINK"), "3"));
        assertEquals("not paired any more", Collections.singletonList("1"),
                AdapterSearch.likely(Arrays.asList("1"), Arrays.asList("OBDII"), "3"));
    }

    @Test
    public void oneAfterTheOtherAndThenTheOneThatWorked() {
        AdapterSearch s = new AdapterSearch(Arrays.asList("1", "2", "3"));
        assertEquals("1", s.next());
        assertEquals("2", s.next());
        s.keep();
        s.again();
        assertEquals("2", s.last());
        assertEquals("2", s.next());
        assertEquals("1", s.next());
        assertEquals("3", s.next());
        assertEquals("2", s.next());
    }

    private final TripMeter trip = new TripMeter();

    /** East along the equator. @return the time at the end */
    private long drive(long from, int seconds, float speed) {
        for (int i = 0; i < seconds; i++) {
            trip.add(0, place, speed, speed > 0 ? 90 : Float.NaN, 5, from + i * 1000L);
            place += speed / 111_200;
        }
        return from + seconds * 1000L;
    }

    private double place = 10;

    @Test
    public void aTripAddsUp() {
        assertFalse("without a place nobody knows how far the car has come", trip.known());
        assertEquals("\u2013", TripMeter.time(-1));
        assertEquals(-1, trip.direction());
        assertTrue(Double.isNaN(trip.average()));
        long t = drive(1000, 60, 0);
        assertEquals("standing is no trip", 0, trip.minutes(t));
        assertTrue(trip.known());
        t = drive(t, 601, 20);
        assertEquals(12_000, trip.metres(), 30);
        assertEquals(20, trip.average(), 0.01);
        assertEquals(10, trip.minutes(t));
        assertEquals("east", 2, trip.direction());
        assertFalse(trip.gaps());
        t = drive(t, 120, 0);
        assertEquals("a red light does not count as driving", 20, trip.average(), 0.2);
        assertEquals("1:05", TripMeter.time(65));
    }

    @Test
    public void aGapIsNeverTooMuch() {
        long t = drive(1000, 100, 20);
        double before = trip.metres();
        place += 5000 / 111_200.0;
        drive(t + 300_000, 2, 20);
        assertEquals(before + 5020, trip.metres(), 40);
        assertTrue(trip.gaps());
        before = trip.metres();
        place += 5;
        drive(t + 400_000, 1, 0);
        assertEquals("a jump of 500 km is a fault", before, trip.metres(), 1);
    }

    @Test
    public void aLongRestEndsTheTrip() {
        long t = drive(1000, 100, 20);
        drive(t + TripMeter.END_MS + 1000, 1, 0);
        assertEquals(0, trip.metres(), 0);
        assertEquals(0, trip.minutes(t + TripMeter.END_MS + 2000));
    }

    @Test
    public void theTripStandsWhereNoValueCan() {
        assertTrue("nobody asked for an adapter", ObdWidget.trip(Phase.NO_PERMISSION, false, false));
        assertFalse("the user has to do something", ObdWidget.trip(Phase.NO_PERMISSION, true, false));
        assertFalse(ObdWidget.trip(Phase.CONNECTED, true, false));
        assertTrue("a car, but every place is empty", ObdWidget.trip(Phase.CONNECTED, true, true));
    }
}
