/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class InternetTest {
    @Test
    public void confirmedInternetComesFirst() {
        int confirmed = Internet.score(true, true, false, false, false);
        int standard = Internet.score(true, false, true, false, false);
        int other = Internet.score(true, false, false, false, false);
        int login = Internet.score(true, false, false, true, false);
        assertTrue(Internet.score(true, true, true, false, false) > confirmed);
        assertTrue(confirmed > standard);
        assertTrue(standard > other);
        assertTrue(other > login);
        assertTrue("still tried", login >= 0);
    }

    @Test
    public void aPlayerThatBlocksTheCheckStillGetsInternet() {
        assertTrue(Internet.score(true, false, true, false, false) >= 0);
        assertTrue("even with wrong facts", Internet.score(false, false, true, false, false) >= 0);
        assertTrue("a network without internet", Internet.score(false, false, false, false, false) < 0);
    }

    @Test
    public void theWifiOfTheAdapterIsNoInternet() {
        assertTrue(Internet.score(true, false, false, false, true) < 0);
        assertTrue("also as the standard network", Internet.score(true, false, true, false, true) < 0);
        assertTrue("adapter and phone in the same real network", Internet.score(true, true, true, false, true) > 0);
    }

    /** Each Network object has its own open lines, so the map must always get the same one. */
    @Test
    public void theSameNetworkIsAlwaysTheSameObject() {
        Internet.Kept<String> kept = new Internet.Kept<>();
        String wifi = new String("wifi");
        String again = new String("wifi");
        assertNotSame(wifi, again);
        assertSame(wifi, kept.of(Arrays.asList(wifi, "phone")).get(0));
        assertSame(wifi, kept.of(Arrays.asList("phone", again)).get(1));
        kept.of(Collections.singletonList("phone"));
        assertSame("forgotten after its end", again, kept.of(Collections.singletonList(again)).get(0));
    }

    @Test
    public void ways() {
        assertEquals(Internet.Way.WIFI, Internet.way(true, false, false, false));
        assertEquals(Internet.Way.BLUETOOTH, Internet.way(false, true, false, false));
        assertEquals(Internet.Way.MOBILE, Internet.way(false, false, true, false));
        assertEquals(Internet.Way.CABLE, Internet.way(false, false, false, true));
        assertEquals(Internet.Way.OTHER, Internet.way(false, false, false, false));
    }

    @Test
    public void retryWaitsLongerEachTimeAndStartsAgainAfterAReset() {
        long[] asked = {0};
        int[] cancelled = {0};
        Retry r = new Retry((ms, body) -> {
            asked[0] = ms;
            return () -> cancelled[0]++;
        }, 5, 10, 20);
        for (long wanted : new long[]{5, 10, 20, 20}) {
            r.soon(() -> { });
            assertEquals(wanted, asked[0]);
        }
        assertEquals("only one waits", 3, cancelled[0]);
        r.cancel();
        r.soon(() -> { });
        assertEquals("a pause is not shortened by hiding", 20, asked[0]);
        r.reset();
        r.soon(() -> { });
        assertEquals(5, asked[0]);
    }
}
