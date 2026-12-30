/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Locale;
import java.util.Random;

public class WorkCountTest {
    private static String report(WorkCount w, long now) {
        Report r = new Report();
        w.collect(now, r);
        return r.toString();
    }

    @Test
    public void countsOnlyWhileHomeIsShown() {
        WorkCount w = new WorkCount();
        w.first(900, 600);
        w.first(5, 5);
        w.shown(true, 1000);
        for (int i = 0; i < 60; i++) {
            w.call();
            w.frame();
            if (i % 2 == 0) w.card("speed");
        }
        w.shown(false, 31_000);
        w.call();
        String s = report(w, 91_000);
        assertTrue(s, s.contains("process_to_first_picture_ms: 900\n"));
        assertTrue(s, s.contains("app_to_first_picture_ms: 600\n"));
        assertTrue(s, s.contains("home_seconds: 30\n"));
        assertTrue(s, s.contains("away_seconds: 60\n"));
        assertTrue(s, s.contains("calls_a_minute: 120\n"));
        assertTrue(s, s.contains("calls_a_minute_away: 1\n"));
        assertTrue(s, s.contains("pictures_a_minute: 120\n"));
        assertTrue(s, s.contains("pictures_a_minute_speed: 60\n"));
    }

    /** The report refuses names that are too long. */
    @Test
    public void everyCardHasAName() {
        WorkCount w = new WorkCount();
        for (String id : new String[]{WidgetSpec.MAP, WidgetSpec.OBD, WidgetSpec.MEDIA}) w.card(id);
        String s = report(w, 0);
        assertTrue(s, !s.contains("not_a_code"));
    }

    @Test
    public void aShortTimeTellsNothing() {
        assertEquals(-1, WorkCount.perMinute(5, WorkCount.LEAST_MS - 1));
        assertEquals(30, WorkCount.perMinute(5, 10_000));
        assertTrue(report(new WorkCount(), 0).contains("process_to_first_picture_ms: -1\n"));
    }

    /** The quick way for whole numbers gives the same text as format(). */
    @Test
    public void wholeNumbersAreRoundedAsBefore() {
        Random random = new Random(1);
        double[] hard = {0, -0.0, 0.5, -0.5, 1.5, 2.5, -2.5, 0.49999999999999994, 99.5, 3999.5, 1e14 + 0.5};
        for (double v : hard) assertEquals(old(v), Units.number(v, 0));
        for (int i = 0; i < 20_000; i++) {
            double v = (random.nextDouble() - 0.5) * Math.pow(10, random.nextInt(9));
            assertEquals(old(v), Units.number(v, 0));
            double half = random.nextInt(10_000) + 0.5;
            assertEquals(old(half), Units.number(half, 0));
        }
    }

    private static String old(double value) {
        String s = String.format(Locale.ROOT, "%.0f", value);
        return s.equals("-0") ? "0" : s;
    }

    @Test
    public void controlCharactersGo() {
        for (char c = 0; c < 300; c++) {
            String s = "a" + c + "b";
            assertEquals(s.replaceAll("\\p{Cntrl}", ""), Key.clean(s));
        }
    }
}
