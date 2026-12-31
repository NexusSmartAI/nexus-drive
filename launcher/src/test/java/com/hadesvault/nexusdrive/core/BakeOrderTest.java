/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BakeOrderTest {
    private final BakeOrder o = new BakeOrder();

    private String part() {
        return o.whole() ? "all" : o.left + "," + o.top + "," + o.right + "," + o.bottom;
    }

    @Test
    public void waitingPartsAreAddedUp() {
        o.part(true, 10, 10, 20, 20);
        assertEquals("10,10,20,20", part());
        int second = o.part(true, 30, 5, 40, 15);
        assertEquals("10,5,40,20", part());
        assertFalse("a late answer to the first", o.isNewest(second - 1));
        o.done();
        o.part(true, 1, 1, 2, 2);
        assertEquals("1,1,2,2", part());
    }

    @Test
    public void aPartNeedsAPictureAndNeverReplacesAWaitingWhole() {
        o.part(false, 1, 1, 2, 2);
        assertEquals("all", part());
        o.part(true, 1, 1, 2, 2);
        assertEquals("the whole one was not carried out", "all", part());
    }

    /** Without this the part of the order that failed would stay wrong. */
    @Test
    public void afterAFailureEverythingIsDrawn() {
        o.part(true, 1, 1, 2, 2);
        assertTrue("once by itself", o.failed());
        o.part(true, 5, 5, 6, 6);
        assertEquals("all", part());
        assertFalse("not for ever", o.failed());
        o.part(true, 5, 5, 6, 6);
        assertEquals("all", part());
        o.done();
        o.part(true, 5, 5, 6, 6);
        assertEquals("5,5,6,6", part());
        assertTrue(o.failed());
    }

    @Test
    public void anAnswerAfterDropIsNotTaken() {
        int n = o.all();
        o.drop();
        assertFalse(o.isNewest(n));
    }
}
