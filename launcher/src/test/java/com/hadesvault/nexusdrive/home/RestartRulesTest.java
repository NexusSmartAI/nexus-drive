/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RestartRulesTest {
    @Test
    public void aBrokenCardComesBackSomeTimesAndThenWaitsForATap() {
        int faults = 0;
        long last = 0;
        int restarts = 0;
        while (true) {
            faults = RestartRules.count(faults, 100);
            long pause = RestartRules.pause(faults);
            if (pause < 0) break;
            assertTrue(pause > last);
            last = pause;
            restarts++;
        }
        assertEquals(4, restarts);
        assertEquals(-1, RestartRules.pause(faults + 1000));
    }

    @Test
    public void aGoodRunForgetsOldFaults() {
        assertEquals(1, RestartRules.count(4, RestartRules.GOOD_MS));
        assertEquals(5, RestartRules.count(4, RestartRules.GOOD_MS - 1));
        assertEquals("nothing has failed", -1, RestartRules.pause(0));
    }
}
