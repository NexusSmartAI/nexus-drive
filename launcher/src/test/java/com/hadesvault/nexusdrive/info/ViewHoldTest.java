/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.RadarNews.Side;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.nexusdrive.core.Views.View;

import org.junit.Test;

public class ViewHoldTest {
    private static final Views ALL = Views.of(3, 3, 3, 3);
    private static final Views NO_LEFT = Views.of(3, 3, 4, 3);

    private final ViewHold hold = new ViewHold();

    /** Says it, and then does what the widget does with its timer. @return how many pictures were drawn until then */
    private int run(Views v, long from, long to) {
        int pictures = hold.says(v, from) ? 1 : 0;
        for (long now = from; ; ) {
            long left = hold.left(now);
            if (left < 0 || now + left >= to) return pictures;
            assertTrue("a timer that finds nothing to do would run for ever", hold.look(now + left));
            now += left;
            pictures++;
        }
    }

    @Test
    public void theFirstWordAndTheEndDoNotWait() {
        assertFalse("grey is drawn already", hold.says(Views.UNKNOWN, 0));
        assertEquals(-1, hold.left(0));
        assertTrue(hold.says(ALL, 10));
        assertTrue(hold.says(Views.UNKNOWN, 20));
        assertTrue(hold.shown().unknown());
        assertTrue(hold.says(NO_LEFT, 30));
        assertTrue("also hatching does not outlive Radar", hold.says(Views.UNKNOWN, 40));
        assertTrue(hold.shown().unknown());
        assertEquals(-1, hold.left(40));
    }

    @Test
    public void theSameAgainDrawsNothing() {
        assertEquals(1, run(ALL, 0, 1000));
        for (int i = 1; i < 60; i++) assertEquals(0, run(ALL, i * 1000, i * 1000 + 1000));
    }

    @Test
    public void aLostViewIsShownAtOnceAndComesBackLater() {
        hold.says(ALL, 0);
        assertTrue(hold.says(NO_LEFT, 100));
        assertEquals(NO_LEFT, hold.shown());
        assertFalse(hold.says(ALL, 200));
        assertEquals(View.NOT, hold.shown().at(Side.LEFT));
        assertEquals(ViewHold.BACK_MS, hold.left(200));
        assertFalse(hold.look(200 + ViewHold.BACK_MS - 1));
        assertTrue(hold.look(200 + ViewHold.BACK_MS));
        assertEquals(ALL, hold.shown());
        assertEquals(-1, hold.left(9000));
    }

    @Test
    public void lessThanBeforeIsNeverHeldBack() {
        hold.says(ALL, 0);
        assertTrue(hold.says(Views.of(2, 3, 3, 3), 10));
        assertTrue(hold.says(Views.of(1, 3, 3, 3), 20));
        assertTrue(hold.says(Views.of(4, 3, 3, 3), 30));
        assertTrue(hold.says(Views.of(4, 0, 3, 3), 40));
        assertEquals(Views.of(4, 0, 3, 3), hold.shown());
    }

    /** The left view comes and goes five times a second for a minute. */
    @Test
    public void aFlickeringViewStaysUnwatched() {
        hold.says(ALL, 0);
        int pictures = 0;
        for (long now = 100; now < 60_000; now += 200) {
            pictures += run(NO_LEFT, now, now + 100);
            assertEquals(View.NOT, hold.shown().at(Side.LEFT));
            pictures += run(ALL, now + 100, now + 200);
            assertEquals(View.NOT, hold.shown().at(Side.LEFT));
        }
        assertEquals(1, pictures);
    }

    /** Whatever the rhythm is. */
    @Test
    public void oneViewNeverCostsMoreThanAPictureInTwoSeconds() {
        for (long rhythm = 50; rhythm < 6000; rhythm += 50) {
            ViewHoldTest t = new ViewHoldTest();
            t.hold.says(ALL, 0);
            int pictures = 0;
            for (long now = 0; now < 120_000; now += 2 * rhythm) {
                pictures += t.run(NO_LEFT, now, now + rhythm);
                pictures += t.run(ALL, now + rhythm, now + 2 * rhythm);
            }
            assertTrue(rhythm + ": " + pictures, pictures <= 61);
        }
    }

    @Test
    public void theStartOfRadarIsDrawnInSteps() {
        assertEquals(1, run(Views.of(1, 1, 1, 1), 0, 500));
        assertEquals(0, run(Views.of(3, 1, 1, 1), 500, 700));
        assertEquals(0, run(Views.of(3, 3, 1, 1), 700, 900));
        assertEquals("all that has come by then, in one picture", 1, run(ALL, 900, 5000));
        assertEquals(ALL, hold.shown());
    }

    /** A camera that tries again and again must not keep the other sides grey. */
    @Test
    public void oneBrokenViewDoesNotHoldUpAnother() {
        hold.says(NO_LEFT, 0);
        hold.says(Views.of(4, 3, 4, 3), 100);
        for (long now = 1000; now < 8000; now += 1000) {
            run(Views.of(3, 3, now % 2000 == 0 ? 4 : 1, 3), now, now + 1000);
        }
        assertEquals(View.YES, hold.shown().at(Side.FRONT));
    }

    @Test
    public void aLostViewDoesNotBringAnotherBackTooEarly() {
        hold.says(NO_LEFT, 0);
        hold.says(Views.of(4, 3, 3, 3), 100);
        assertEquals("first the loss", View.NOT, hold.shown().at(Side.FRONT));
        assertEquals(View.NOT, hold.shown().at(Side.LEFT));
        assertTrue(hold.look(100 + ViewHold.APART_MS));
        assertEquals(View.YES, hold.shown().at(Side.LEFT));
    }
}
