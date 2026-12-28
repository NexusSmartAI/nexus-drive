/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Units;

import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

public class DecodeTest {
    private static final Units METRIC = new Units(Units.Speed.KMH, Units.Temperature.CELSIUS);
    private static final Units IMPERIAL = new Units(Units.Speed.MPH, Units.Temperature.FAHRENHEIT);

    private static double read(Metric m, String data) {
        String payload = "41" + m.command().substring(2) + data;
        return m.read(Lines.can(m.command(), "7E8" + String.format(Locale.ROOT, "%02X", payload.length() / 2) + payload));
    }

    @Test
    public void formulas() {
        assertEquals(100, read(Metric.LOAD, "FF"), 0);
        assertEquals(-40, read(Metric.COOLANT, "00"), 0);
        assertEquals(215, read(Metric.COOLANT, "FF"), 0);
        assertEquals(16383.75, read(Metric.ENGINE_SPEED, "FFFF"), 0);
        assertEquals(255, read(Metric.SPEED, "FF"), 0);
        assertEquals(-64, read(Metric.IGNITION, "00"), 0);
        assertEquals(63.5, read(Metric.IGNITION, "FF"), 0);
        assertEquals(655.35, read(Metric.AIR_FLOW, "FFFF"), 1e-9);
        assertEquals(-100, read(Metric.TRIM_SHORT, "00"), 0);
        assertEquals(0, read(Metric.TRIM_LONG, "80"), 0);
        assertEquals(99.2, read(Metric.TRIM_LONG, "FF"), 0.05);
        assertEquals(765, read(Metric.FUEL_PRESSURE, "FF"), 0);
        assertEquals(655350, read(Metric.RAIL_PRESSURE, "FFFF"), 0);
        assertEquals(6513.5, read(Metric.CATALYST, "FFFF"), 1e-9);
        assertEquals(65.535, read(Metric.MODULE_VOLTAGE, "FFFF"), 1e-9);
        assertEquals(1, read(Metric.LAMBDA, "8000"), 1e-9);
        assertEquals(25700, read(Metric.LOAD_ABSOLUTE, "FFFF"), 1e-9);
        assertEquals(3276.75, read(Metric.FUEL_RATE, "FFFF"), 1e-9);
        assertEquals(-125, read(Metric.TORQUE, "00"), 0);
        assertEquals(258, read(Metric.RUN_TIME, "0102"), 0);
        assertEquals(80, read(Metric.HYBRID_BATTERY, "CC"), 0);
    }

    @Test
    public void missingBytesAreUnknownNotZero() {
        assertTrue(Double.isNaN(read(Metric.ENGINE_SPEED, "1A")));
        assertTrue(Double.isNaN(read(Metric.COOLANT, "")));
        assertTrue(Double.isNaN(Metric.COOLANT.read(Lines.can("0105", "NO DATA"))));
        assertEquals(Units.DASH, Metric.COOLANT.format(Double.NaN, METRIC));
        assertEquals(Units.DASH, Metric.DISTANCE_CLEARED.format(Double.NaN, METRIC));
    }

    @Test
    public void unitsOfTheUser() {
        assertEquals("100", Metric.SPEED.format(100, METRIC));
        assertEquals("62", Metric.SPEED.format(100, IMPERIAL));
        assertEquals("90", Metric.COOLANT.format(90, METRIC));
        assertEquals("194", Metric.COOLANT.format(90, IMPERIAL));
        assertEquals("12.4", Metric.BATTERY.format(12.41, METRIC));
        assertEquals("5", Metric.RUN_TIME.format(300, METRIC));
        assertEquals("120", Metric.DISTANCE_CLEARED.format(120, METRIC));
    }

    @Test
    public void metricsAreUniqueAndPassTheGate() {
        Set<String> ids = new HashSet<>();
        Set<Integer> pids = new HashSet<>();
        for (Metric m : Metric.values()) {
            assertTrue(m.id, ids.add(m.id) && pids.add(m.pid));
            assertTrue(m.id, ObdGate.allowed(m.command()));
            assertEquals(m, Metric.byId(m.id));
            assertTrue(m.id, m.id.length() <= 30);
        }
        for (int block = 0; block <= PidSet.LAST_BLOCK; block += 0x20) {
            assertTrue(ObdGate.allowed(PidSet.command(block)));
        }
        assertNull(Metric.byId("nothing"));
    }

    @Test
    public void supportedValues() {
        PidSet set = new PidSet();
        assertTrue(set.add(0, Lines.can("0100", "7E8064100BE3FA813\r7E906410080000001\r")));
        assertTrue(set.has(0x01) && set.has(0x0C) && set.has(0x0D) && set.has(0x1F) && set.has(0x20));
        assertFalse(set.has(0x02) || set.has(0x08) || set.has(0x0A));
        assertEquals(0x20, set.blockAfter(0));
        assertEquals(-1, set.blockAfter(0x20));
        assertTrue(set.metrics().contains(Metric.BATTERY));
        assertFalse(set.metrics().contains(Metric.FUEL_LEVEL));
        assertFalse(new PidSet().add(0, Lines.can("0100", "7E8034100BE\r")));
    }

    @Test
    public void blocksEndAtTheLastOne() {
        PidSet set = new PidSet();
        for (int b = 0; b <= 0xE0; b += 0x20) {
            String hex = String.format(Locale.ROOT, "%02X", b);
            assertTrue(set.add(b, Lines.can("01" + hex, "7E80641" + hex + "FFFFFFFF")));
        }
        assertEquals(0xE0, set.blockAfter(0xC0));
        assertEquals(-1, set.blockAfter(0xE0));
    }

    @Test
    public void faultCodesOnCan() {
        FaultCodes f = FaultCodes.of(Lines.can("03", "7E806430203014196\r7E9024300\r"));
        assertEquals(FaultCodes.Result.READ, f.result);
        assertEquals(Arrays.asList("P0301", "C0196"), f.codes);
        f = FaultCodes.of(Lines.can("07", "7E8024700\r"));
        assertEquals(FaultCodes.Result.READ, f.result);
        assertEquals(Collections.emptyList(), f.codes);
    }

    @Test
    public void faultCodesOnOlderLines() {
        String raw = Lines.sum("486B1043013300000000") + "\r" + Lines.sum("486B10430301C1000000") + "\r";
        FaultCodes f = FaultCodes.of(ReplyParser.parse(raw, "03", Protocol.ISO_9141, true));
        assertEquals(Arrays.asList("P0133", "P0301", "U0100"), f.codes);
    }

    @Test
    public void noAnswerIsNotNoCodes() {
        assertEquals(FaultCodes.Result.NO_ANSWER, FaultCodes.of(Lines.can("03", "NO DATA")).result);
        assertEquals(FaultCodes.Result.NOT_OFFERED, FaultCodes.of(Lines.can("0A", "7E8037F0A11")).result);
        // The count promises more than was sent.
        assertEquals(FaultCodes.Result.NO_ANSWER, FaultCodes.of(Lines.can("03", "7E80443050301")).result);
        // One of two units was not readable.
        assertEquals(FaultCodes.Result.NO_ANSWER, FaultCodes.of(Lines.can("03", "7E8024300\r7E9044302\r")).result);
    }

    @Test
    public void codeNames() {
        assertEquals("P0000", FaultCodes.name(0, 0));
        assertEquals("P3FFF", FaultCodes.name(0x3F, 0xFF));
        assertEquals("B1A2F", FaultCodes.name(0x9A, 0x2F));
        assertTrue(FaultCodes.generic("P0A80"));
        assertTrue(FaultCodes.generic("P2096"));
        assertTrue(FaultCodes.generic("P3400"));
        assertFalse(FaultCodes.generic("P1300"));
        assertFalse(FaultCodes.generic("P3000"));
        assertFalse(FaultCodes.generic("U1000"));
    }

    @Test
    public void readiness() {
        // Lamp on, 2 codes; all three continuous tests there, fuel waiting; catalyst done, oxygen sensor waiting.
        Readiness r = Readiness.of(Lines.can("0101", "7E8064101822721 20".replace(" ", "")));
        assertTrue(r.lampOn);
        assertEquals(2, r.codeCount);
        assertEquals(5, r.monitors.size());
        assertTrue(r.monitors.get(0).complete);
        assertFalse(r.monitors.get(1).complete);
        assertTrue(r.monitors.get(3).complete);
        assertFalse(r.monitors.get(4).complete);
        assertNull(Readiness.of(Lines.can("0101", "NO DATA")));
    }

    @Test
    public void readinessJoinsUnits() {
        Readiness r = Readiness.of(Lines.can("0101", "7E8064101000001 00\r7E906410181000101\r".replace(" ", "")));
        assertTrue(r.lampOn);
        assertEquals(1, r.codeCount);
        assertEquals(1, r.monitors.size());
        assertFalse(r.monitors.get(0).complete);
    }

    @Test
    public void vehicleNumber() {
        assertEquals("1HGCM82633A004352", VehicleId.of(Lines.can("0902",
                "7E8101449020131484743\r".replace("484743", "4847") + "7E821434D3832363333\r7E82241303034333532\r")));
        StringBuilder old = new StringBuilder();
        for (String part : new String[]{"0100000031", "0248474 34D".replace(" ", ""), "0338323633", "0433413030",
                "0534333532"}) {
            old.append(Lines.sum("486B104902" + part)).append('\r');
        }
        assertEquals("1HGCM82633A004352",
                VehicleId.of(ReplyParser.parse(old.toString(), "0902", Protocol.ISO_9141, true)));
    }

    @Test
    public void japaneseChassisNumber() {
        // "ABC-1234567" filled up with zero bytes.
        assertEquals("ABC-1234567", VehicleId.of(Lines.can("0902",
                "7E8101449020100000000\r".replace("00000000", "000000") + "7E82100000041424 32D\r".replace(" ", "")
                        + "7E82231323334353637\r")));
    }

    @Test
    public void badVehicleNumbers() {
        assertNull(VehicleId.of(Lines.can("0902", "NO DATA")));
        assertNull(VehicleId.of(Lines.can("0902", "7E8054902013141\r")));
        assertNull(VehicleId.of(Lines.can("0902", "7E8074902013C41423E\r")));
    }

    @Test
    public void protocolNumbers() {
        assertEquals(Protocol.CAN_SHORT, Protocol.fromNumber("A6\r\r"));
        assertEquals(Protocol.CAN_SHORT, Protocol.fromNumber("6"));
        assertEquals(Protocol.CAN_LONG, Protocol.fromNumber("ATDPN\rA7\r"));
        assertEquals(Protocol.KWP, Protocol.fromNumber("A5"));
        assertEquals(Protocol.OTHER, Protocol.fromNumber("A"));
        assertEquals(Protocol.OTHER, Protocol.fromNumber("AA"));
        assertEquals(Protocol.UNKNOWN, Protocol.fromNumber("?"));
        assertEquals(Protocol.UNKNOWN, Protocol.fromNumber(""));
    }

    @Test
    public void voltage() {
        assertEquals(12.4, ElmSession.voltage("12.4V\r\r"), 0);
        assertEquals(14.1, ElmSession.voltage("ATRV\r14.1V"), 0);
        assertEquals(12.6, ElmSession.voltage("12.6"), 0);
        for (String bad : new String[]{"", "?", "0.0V", "99.9V", "-12.4.4V", "112.4V", "V"}) {
            assertTrue(bad, Double.isNaN(ElmSession.voltage(bad)));
        }
    }

    @Test
    public void codeTexts() throws Exception {
        File file = new File("src/main/res/values/obd_codes.xml");
        if (!file.exists()) file = new File("launcher/src/main/res/values/obd_codes.xml");
        NodeList items = ((Element) DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("string-array").item(0)).getElementsByTagName("item");
        String[] lines = new String[items.getLength()];
        for (int i = 0; i < lines.length; i++) {
            lines[i] = items.item(i).getTextContent();
            assertTrue(lines[i], lines[i].matches("[PCBU][0-3][0-9A-F]{3}\\|[A-Z].{5,70}"));
            assertTrue(lines[i], FaultCodes.generic(lines[i].substring(0, 5)));
            // Android would need these escaped.
            assertFalse(lines[i], lines[i].matches(".*['\"\\\\@?].*"));
        }
        Map<String, String> map = CodeTexts.of(lines);
        assertEquals("a code is there twice", lines.length, map.size());
        assertTrue(lines.length > 150);
        assertNotNull(map.get("P0420"));
    }
}
