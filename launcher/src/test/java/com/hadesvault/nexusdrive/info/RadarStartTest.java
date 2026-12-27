package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RadarStartTest {
    @Test
    public void startsOnlyOnceAndWaitsForAnAnswerOfRadar() {
        RadarStart s = new RadarStart();
        assertFalse(s.now(RadarSign.CONNECTING));
        assertFalse(s.now(RadarSign.NOT_APPROVED));
        assertFalse(s.now(RadarSign.MISSING));
        assertTrue(s.now(RadarSign.STOPPED));
        assertFalse(s.now(RadarSign.STOPPED));
    }

    @Test
    public void aRadarThatTheUserStopsStaysStopped() {
        for (RadarSign running : new RadarSign[]{RadarSign.LIVE, RadarSign.NO_PICTURE}) {
            RadarStart s = new RadarStart();
            assertFalse(s.now(running));
            assertFalse(s.now(RadarSign.STOPPED));
        }
    }
}
