/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

public class JsonTest {
    @Test
    public void readsAllKinds() throws Json.BadJson {
        Map<String, Object> m = Json.map(Json.parse(
                " { \"a\" : [1, -2.5e1, true, false, null, {}], \"b\\n\\u0041\" : \"x\\\"\" , \"c\":[] } "));
        assertEquals(Arrays.asList(1.0, -25.0, true, false, null, new java.util.HashMap<>()), m.get("a"));
        assertEquals("x\"", m.get("b\nA"));
        assertTrue(Json.list(m.get("c")).isEmpty());
        assertNull(Json.parse("null"));
        assertTrue(Double.isNaN(Json.number("5")));
        assertTrue(Json.map("no map").isEmpty());
    }

    @Test
    public void refusesBadText() {
        String[] bad = {"", " ", "{", "[1,]", "[1 2]", "{\"a\"}", "{a:1}", "{\"a\":1,}", "01", "1.", "+1", "NaN", "--1",
                "tru", "\"\\x\"", "\"\\u00g0\"", "\"open", "\"a\nb\"", "1 1", "]",
                "[".repeat(100000), "[" + "1,".repeat(100000) + "1]", "1".repeat(1000)};
        for (String s : bad) {
            try {
                Json.parse(s);
                fail(s.substring(0, Math.min(20, s.length())));
            } catch (Json.BadJson expected) {
                // Refused without a crash.
            }
        }
    }
}
