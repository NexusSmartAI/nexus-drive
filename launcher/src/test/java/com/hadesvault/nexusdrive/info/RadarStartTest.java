/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RadarStartTest {
    private long saved = -1;

    /** As the card does it. */
    private boolean answer(RadarSign sign, long boot) {
        boolean start = RadarStart.now(sign, boot, saved);
        if (RadarStart.counts(sign)) saved = boot;
        return start;
    }

    @Test
    public void startsOnceAndWaitsForAnAnswerOfRadar() {
        for (RadarSign s : new RadarSign[]{RadarSign.CONNECTING, RadarSign.NOT_APPROVED, RadarSign.MISSING}) {
            assertFalse(answer(s, 7));
            assertEquals(-1, saved);
        }
        assertTrue(answer(RadarSign.STOPPED, 7));
        assertFalse("also in a new process of the launcher", answer(RadarSign.STOPPED, 7));
        assertTrue("the player was started again", answer(RadarSign.STOPPED, 8));
    }

    @Test
    public void aRadarThatTheUserStopsStaysStopped() {
        for (RadarSign running : new RadarSign[]{RadarSign.LIVE, RadarSign.NO_PICTURE}) {
            saved = 6;
            assertFalse(answer(running, 7));
            assertFalse(answer(RadarSign.STOPPED, 7));
        }
    }

    @Test
    public void withoutTheNumberOfTheStartOnlyATapStartsRadar() {
        assertFalse(answer(RadarSign.STOPPED, -1));
        saved = 5;
        assertFalse(answer(RadarSign.STOPPED, -1));
    }
}
