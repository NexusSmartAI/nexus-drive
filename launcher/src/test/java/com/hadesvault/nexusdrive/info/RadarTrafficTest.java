/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;

import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.radar.core.around.Traffic;

import org.junit.Test;

public class RadarTrafficTest {
    @Test
    public void radarGetsTheSideOfTheRoadOfTheMap() {
        assertEquals(Traffic.LEFT_HAND, RadarTraffic.of(CoreKeys.Traffic.LEFT));
        assertEquals(Traffic.RIGHT_HAND, RadarTraffic.of(CoreKeys.Traffic.RIGHT));
        assertEquals("nothing is guessed", Traffic.UNKNOWN, RadarTraffic.of(CoreKeys.Traffic.UNKNOWN));
    }
}
