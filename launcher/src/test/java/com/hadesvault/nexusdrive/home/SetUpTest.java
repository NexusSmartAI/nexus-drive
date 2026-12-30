/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import com.hadesvault.nexusdrive.core.CoreKeys.Traffic;

public class SetUpTest {
    @Test
    public void asksOnlyForWhatIsNeeded() {
        String fine = "android.permission.ACCESS_FINE_LOCATION", coarse = "android.permission.ACCESS_COARSE_LOCATION";
        String files = "android.permission.READ_EXTERNAL_STORAGE", near = "android.permission.BLUETOOTH_CONNECT";
        // What Radar needs here is tested in RadarNeedsTest of NexusRadar.
        assertEquals(Arrays.asList(coarse, fine, files), SetUp.wanted(28, Arrays.asList(coarse, fine, files)));
        assertEquals(Arrays.asList(fine, coarse), SetUp.wanted(28, Collections.emptyList()));
        assertEquals(Arrays.asList(coarse, fine, near), SetUp.wanted(31, Arrays.asList(coarse, fine)));
    }

    @Test
    public void theDriverSitsAsUsualInTheCountry() {
        assertTrue(HomeKeys.driverRight(HomeKeys.Side.AUTO, Traffic.LEFT));
        assertFalse(HomeKeys.driverRight(HomeKeys.Side.AUTO, Traffic.RIGHT));
        assertFalse(HomeKeys.driverRight(HomeKeys.Side.AUTO, Traffic.UNKNOWN));
        assertFalse(HomeKeys.driverRight(HomeKeys.Side.LEFT, Traffic.LEFT));
        assertTrue(HomeKeys.driverRight(HomeKeys.Side.RIGHT, Traffic.RIGHT));
    }
}
