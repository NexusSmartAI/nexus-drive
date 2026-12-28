/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class CarFactsTest {
    private long now;

    private Map<String, Object> read(FakeAdapter a) throws Exception {
        a.each = () -> now += 40;
        ElmSession.Watch watch = new ElmSession.Watch() {
            @Override
            public void arm(long limitMs) {
            }

            @Override
            public void disarm() {
            }

            @Override
            public void pause(long ms) {
            }
        };
        ElmSession s = new ElmSession(a.gate(), a.input(), watch);
        s.start();
        s.findCar();
        a.commands.clear();
        return CarFacts.read(s, () -> now);
    }

    /** A CAN answer in several frames. */
    private static String frames(String hex) {
        StringBuilder b = new StringBuilder(String.format("7E8 1%03X ", hex.length() / 2)).append(hex, 0, 12).append('\r');
        for (int at = 12, n = 1; at < hex.length(); at += 14, n++) {
            String part = hex.substring(at, Math.min(hex.length(), at + 14));
            b.append("7E8 2").append(Integer.toHexString(n & 15)).append(part).append('\r');
        }
        return b.toString().replace(" ", "").toUpperCase(java.util.Locale.ROOT) + "\r>";
    }

    private static String hex(String text, int length) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < length; i++) b.append(String.format("%02X", i < text.length() ? (int) text.charAt(i) : 0));
        return b.toString();
    }

    @Test
    public void readsNamesAndTimesButNoSerialNumber() throws Exception {
        FakeAdapter a = new FakeAdapter();
        a.answers.put("0904", frames("490401" + hex("37805-5R0-A01", 16)));
        a.answers.put("090A", frames("490A01" + hex("ECM", 4) + hex("-EngineControl", 16)));
        Map<String, Object> f = read(a);
        assertEquals("ELM327 v1.5", f.get("adapter"));
        assertEquals("can_short", f.get("protocol"));
        assertEquals(Collections.singletonList("7E8: 37805-5R0-A01"), f.get("calibration"));
        assertEquals(Collections.singletonList("7E8: ECM -EngineControl"), f.get("units"));
        assertEquals("1HGCM826", f.get("vehicle_type"));
        assertFalse("no whole number", f.toString().contains("1HGCM8263"));
        assertTrue(((List<?>) f.get("values")).containsAll(Arrays.asList("04", "05", "0C", "0D")));
        assertEquals(40L, ((Map<?, ?>) f.get("answer_ms")).get("0904"));
        assertEquals(Arrays.asList("0100", "0120", "0140", "0904", "090A", "0902"), a.commands);
    }

    @Test
    public void aCarThatAnswersNothingGivesEmptyLists() throws Exception {
        FakeAdapter a = new FakeAdapter();
        a.answers.remove("0902");
        Map<String, Object> f = read(a);
        assertEquals(Collections.emptyList(), f.get("calibration"));
        assertEquals("unknown", f.get("vehicle_type"));
    }

    @Test
    public void onlyTheModelOfAVehicleNumberStays() {
        assertEquals("GM4", CarFacts.vehicleType("GM4-1234567"));
        assertEquals("DAA", CarFacts.vehicleType("DAA1234567"));
        assertEquals("1HGCM826", CarFacts.vehicleType("1HGCM82633A004352"));
        assertEquals("unknown", CarFacts.vehicleType(null));
        assertNull(new LinkBoard().facts());
    }
}
