/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CameraTroubleTest {
    private static final long MINUTE = 60000;
    private final CameraTrouble trouble = new CameraTrouble();

    private long failAgain(String code, long now) {
        trouble.stopped("0", code, false, now, 0);
        return trouble.left("0", now, 0);
    }

    @Test
    public void aCameraThatStartsLateIsStillFound() {
        long now = 0;
        for (int i = 0; i < 50; i++) {
            long pause = failAgain("error", now);
            assertTrue(pause >= 10000 && pause <= 15 * MINUTE);
            now += pause;
            assertEquals(0, trouble.left("0", now, 0));
        }
        assertEquals(50, trouble.tries());
    }

    @Test
    public void drivingBackwardsIsNoTrouble() {
        failAgain("error", 0);
        for (int i = 0; i < 50; i++) assertEquals(CameraRules.REVERSING_MS, failAgain("reversing", 0));
        assertEquals(1, trouble.tries());
        assertEquals("reversing", trouble.code());
    }

    @Test
    public void goingAwayAndBackDoesNotShortenThePause() {
        for (int i = 0; i < 4; i++) failAgain("frozen", 0);
        assertEquals(5 * MINUTE, trouble.left("0", 0, 0));
        assertEquals(4 * MINUTE, trouble.left("0", MINUTE, 0));
        assertEquals("frozen", trouble.code());
        assertEquals("another camera", 0, trouble.left("1", MINUTE, 0));
    }

    @Test
    public void aSleepOfThePlayerOrAGoodRunIsANewStart() {
        for (int i = 0; i < 9; i++) failAgain("error", 0);
        assertEquals(0, trouble.left("0", 1000, CameraTrouble.SLEPT_MS));
        for (int i = 0; i < 9; i++) failAgain("error", 0);
        trouble.running();
        assertEquals("", trouble.code());
        assertEquals("a short run does not count", 15 * MINUTE, failAgain("error", 0));
        trouble.stopped("0", "error", true, 0, 0);
        assertEquals(10000, trouble.left("0", 0, 0));
    }

    @Test
    public void aCameraThatAppearsEndsTheLongPause() {
        for (int i = 0; i < 9; i++) failAgain("no_camera", 0);
        trouble.appeared(1000, 5000);
        assertEquals(5000, trouble.left("0", 1000, 0));
        trouble.appeared(2000, 60000);
        assertEquals("never longer", 4000, trouble.left("0", 2000, 0));
    }

    @Test
    public void onlyARefusalWaitsForATap() {
        assertEquals(-1, failAgain("refused", 0));
        trouble.appeared(0, 5000);
        assertEquals(-1, trouble.left("0", 100 * MINUTE, 0));
        trouble.clear();
        assertEquals(0, trouble.left("0", 0, 0));
    }

    @Test
    public void waitingForABusyCameraIsNoFailure() {
        for (int i = 0; i < 30; i++) assertTrue(failAgain("busy", 0) <= MINUTE);
        assertEquals(0, trouble.tries());
        assertEquals(10000, failAgain("error", 0));
    }
}
