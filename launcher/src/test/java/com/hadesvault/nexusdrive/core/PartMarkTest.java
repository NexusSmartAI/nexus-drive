/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PartMarkTest {
    private static final String DATE = "Mon, 07 Dec 2026 10:00:00 GMT";

    @Test
    public void goesOnOnlyWithTheSameFile() {
        PartMark m = PartMark.parse(PartMark.of(DATE, "\"abc\"", 10_000_000).text());
        assertEquals("mirrors agree about the date", DATE, m.version);
        assertEquals(10_000_000, m.total);
        assertEquals("almost nothing there", 0, m.from(1000));
        assertEquals("damaged: more than the file has", 0, m.from(10_000_001));
        long from = m.from(5_000_000);
        assertTrue(from < 5_000_000 && from > 4_700_000 && from % 4096 == 0);
        assertTrue(m.continues("bytes " + from + "-9999999/10000000", from));
        assertFalse(m.continues("bytes " + from + "-9999999/10000001", from));
        assertFalse(m.continues("bytes 0-9999999/10000000", from));
        assertFalse(m.continues(null, from));
    }

    @Test
    public void withoutASureMarkThereIsNoGoingOn() {
        assertNull(PartMark.of("", null, 5));
        assertNull("a weak tag", PartMark.of(null, "W/\"abc\"", 5));
        assertNull("size unknown", PartMark.of(DATE, null, -1));
        assertEquals("\"abc\"", PartMark.of(null, "\"abc\"", 5).version);
        assertNull(PartMark.parse(""));
        assertNull("the power went off while writing", PartMark.parse(DATE + "\n12"));
        assertEquals(200, PartMark.totalOf("bytes 0-59/200"));
        assertEquals(-1, PartMark.totalOf("bytes 0-59/*"));
    }

    @Test
    public void theMakers360AppIsFoundByItsNames() {
        assertEquals("com.example.view/com.example.view.Main", View360.component("com.example.view", ".Main", false));
        assertEquals(View360.COMPONENT, View360.component("", "", true));
        assertEquals("", View360.component("com.example.view", "", false));
        assertEquals("", View360.component("x y", "z", false));
    }
}
