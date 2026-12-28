/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.obd.Reply.Status;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

public class ReplyParserTest {
    private static Status status(String raw) {
        return Lines.can("010C", raw).status;
    }

    @Test
    public void crcMatchesThePublishedCheckValue() {
        assertEquals(0x4B, ReplyParser.crc("123456789".getBytes(StandardCharsets.US_ASCII), 9));
    }

    @Test
    public void singleCanFrame() {
        Reply r = Lines.can("010C", "7E804410C1AF8\r\r");
        assertTrue(r.ok());
        assertFalse(r.damaged);
        assertEquals(1726, Metric.ENGINE_SPEED.read(r), 0);
    }

    @Test
    public void echoSpacesPaddingAndProgressWords() {
        for (String raw : new String[]{"010C\r7E8 04 41 0C 1A F8 \r\r", "010C\r\n7E804410C1AF8AAAAAA\r\n",
                "SEARCHING...\r7E804410C1AF8", "SEARCHING...7E804410C1AF8", "7e8 04 41 0c 1a f8\r"}) {
            assertEquals(raw, 1726, Metric.ENGINE_SPEED.read(Lines.can("010C", raw)), 0);
        }
    }

    @Test
    public void severalUnitsAreSorted() {
        Reply r = Lines.can("010C", "7EA04410C0000\r7E804410C1AF8\r");
        assertEquals(2, r.messages.size());
        assertEquals(0x7E8, r.messages.get(0).ecu);
        assertEquals(1726, Metric.ENGINE_SPEED.read(r), 0);
    }

    @Test
    public void longCan() {
        Reply r = ReplyParser.parse("18DAF11004410C1AF8\r", "010C", Protocol.CAN_LONG, true);
        assertEquals(1726, Metric.ENGINE_SPEED.read(r), 0);
        assertEquals(0x18DAF110, r.messages.get(0).ecu);
        r = ReplyParser.parse("18DAF11004410C1AF8\r", "010C", Protocol.UNKNOWN, true);
        assertTrue(r.ok());
        assertFalse(ReplyParser.parse("18DB331004410C1AF8\r", "010C", Protocol.CAN_LONG, true).ok());
    }

    @Test
    public void multiFrameOfTwoUnitsMixed() {
        String raw = "7E8100A430401010102\r7E9100A430402010202\r7E821010301040000\r7E921020302040000\r";
        Reply r = Lines.can("03", raw);
        assertTrue(r.ok());
        assertFalse(r.damaged);
        assertEquals(2, r.messages.size());
        assertEquals(10, r.messages.get(0).length());
        assertEquals(0x04, r.messages.get(0).at(9));
        assertEquals(0x7E9, r.messages.get(1).ecu);
    }

    @Test
    public void lostFrameGivesNoMessage() {
        Reply r = Lines.can("0902", "7E8101449020131484D\r7E82231323334353637\r");
        assertFalse(r.ok());
        assertTrue(r.damaged);
        r = Lines.can("0902", "7E8101449020131484D\r");
        assertFalse(r.ok());
        assertTrue(r.damaged);
    }

    @Test
    public void sequenceNumbersWrapAround() {
        StringBuilder b = new StringBuilder("7E810FF434901010102\r");
        int got = 6;
        for (int n = 1; got < 0xFF; n++) {
            b.append("7E8").append(String.format("%02X", 0x20 | n & 15)).append("01020304050607\r");
            got += 7;
        }
        Reply r = Lines.can("03", b.toString());
        assertTrue(r.ok());
        assertFalse(r.damaged);
        assertEquals(255, r.messages.get(0).length());
    }

    @Test
    public void olderProtocols() {
        String iso = Lines.sum("486B10410C1AF8");
        assertEquals(1726, Metric.ENGINE_SPEED.read(ReplyParser.parse(iso, "010C", Protocol.ISO_9141, true)), 0);
        String kwp = Lines.sum("84F110410C1AF8");
        assertEquals(1726, Metric.ENGINE_SPEED.read(ReplyParser.parse(kwp, "010C", Protocol.KWP, true)), 0);
        String kwpLong = Lines.sum("80F11004410C1AF8");
        assertEquals(1726, Metric.ENGINE_SPEED.read(ReplyParser.parse(kwpLong, "010C", Protocol.KWP, true)), 0);
        String pwm = Lines.crc("416B10410C1AF8");
        assertEquals(1726, Metric.ENGINE_SPEED.read(ReplyParser.parse(pwm, "010C", Protocol.J1850_PWM, true)), 0);
        for (String line : new String[]{iso, kwp, kwpLong, pwm}) {
            assertTrue(line, ReplyParser.parse("BUS INIT: ...OK\r" + line, "010C", Protocol.UNKNOWN, true).ok());
        }
    }

    @Test
    public void wrongCheckByteIsDropped() {
        Reply r = ReplyParser.parse("486B10410C1AF800", "010C", Protocol.ISO_9141, true);
        assertFalse(r.ok());
        assertTrue(r.damaged);
        assertTrue(Double.isNaN(Metric.ENGINE_SPEED.read(r)));
    }

    @Test
    public void withoutHeaders() {
        Reply r = ReplyParser.parse("410C1AF8\r", "010C", Protocol.CAN_SHORT, false);
        assertEquals(1726, Metric.ENGINE_SPEED.read(r), 0);
        r = ReplyParser.parse("014\r0:490201314847\r1:434D3832363333\r2:41303034333532\r", "0902",
                Protocol.CAN_SHORT, false);
        assertTrue(r.ok());
        assertEquals("1HGCM82633A004352", VehicleId.of(r));
        assertFalse(ReplyParser.parse("014\r0:490201314847\r2:41303034333532\r", "0902", Protocol.CAN_SHORT,
                false).ok());
    }

    @Test
    public void notices() {
        assertEquals(Status.NO_DATA, status("NO DATA\r\r"));
        assertEquals(Status.NO_CAR, status("SEARCHING...\rUNABLE TO CONNECT\r"));
        assertEquals(Status.NO_CAR, status("BUS INIT: ...ERROR\r"));
        assertEquals(Status.FAULT, status("STOPPED\r"));
        assertEquals(Status.FAULT, status("CAN ERROR"));
        assertEquals(Status.FAULT, status("BUFFER FULL"));
        assertEquals(Status.FAULT, status("7E804410C1AF8 <RX ERROR"));
        assertEquals(Status.FAULT, status("ERR94"));
        assertEquals(Status.NOT_UNDERSTOOD, status("?\r"));
        assertEquals(Status.RESTARTED, status("\r\rELM327 v1.5\r\r"));
        assertEquals(Status.RESTARTED, status("LV RESET"));
        assertEquals(Status.REFUSED, status("7E8037F0112\r"));
        assertEquals(Status.GARBAGE, status(""));
        assertEquals(Status.GARBAGE, status("hello, world"));
    }

    @Test
    public void pleaseWaitIsNotARefusal() {
        Reply r = Lines.can("0902", "7E8037F0978\r7E8101449020131484D\r7E82131323334353637\r7E82231323334353637\r");
        assertTrue(r.ok());
    }

    @Test
    public void answerToAnotherQuestionIsNotTaken() {
        assertEquals(Status.GARBAGE, status("7E803410D32\r"));
        assertEquals(Status.GARBAGE, status("7E804420C1AF8\r"));
        assertEquals(Status.GARBAGE, status("12304410C1AF8\r"));
    }

    @Test
    public void damageIsReportedNextToGoodData() {
        Reply r = Lines.can("03", "7E80443010301\r7E8xx\r");
        assertTrue(r.ok());
        assertTrue(r.damaged);
    }

    @Test
    public void randomGarbageNeverThrows() {
        Random random = new Random(7);
        String alphabet = "0123456789ABCDEF0123456789ABCDEF7E8\r\n :>?.<\0xK\u00FF\u0131\u00DF";
        String[] commands = {"0100", "010C", "03", "0902", "0A", "020C00"};
        for (int i = 0; i < 60_000; i++) {
            StringBuilder b = new StringBuilder();
            int length = random.nextInt(80);
            for (int k = 0; k < length; k++) {
                if (random.nextInt(9) == 0) b.append(random.nextBoolean() ? "\r7E81" : "\r7E82");
                b.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            for (Protocol p : Protocol.values()) {
                Reply r = ReplyParser.parse(b.toString(), commands[i % commands.length], p, i % 3 != 0);
                FaultCodes.of(r);
                Readiness.of(r);
                VehicleId.of(r);
                new PidSet().add(0, r);
                for (Metric m : Metric.values()) m.read(r);
            }
            ElmSession.voltage(b.toString());
            Protocol.fromNumber(b.toString());
        }
    }

    @Test
    public void manyLinesAreBounded() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5000; i++) b.append("7E803410D32\r");
        Reply r = Lines.can("010D", b.toString());
        assertTrue(r.messages.size() <= 1024);
        assertTrue(r.damaged);
    }
}
