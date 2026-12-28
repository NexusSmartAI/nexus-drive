/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public class ObdGateTest {
    private static final List<String> SETUP = Arrays.asList("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATM0", "ATAT1",
            "ATSW00", "ATTP0", "ATDPN", "ATRV");
    private final ByteArrayOutputStream wire = new ByteArrayOutputStream();
    private final ObdGate gate = new ObdGate(wire);

    private static String hex(int b) {
        return String.format(Locale.ROOT, "%02X", b);
    }

    /** What the specification allows, written a second time and in another way than in the gate. */
    private static Set<String> specified() {
        Set<String> all = new HashSet<>(SETUP);
        Collections.addAll(all, "03", "07", "0A");
        for (int i = 0; i < 256; i++) {
            all.add("01" + hex(i));
            all.add("09" + hex(i));
            all.add("02" + hex(i) + "00");
        }
        return all;
    }

    private void refused(String command) {
        assertFalse("allowed: " + command, ObdGate.allowed(command));
        try {
            gate.send(command);
            fail("sent: " + command);
        } catch (IllegalArgumentException e) {
            // Expected.
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        assertEquals("something was written for: " + command, 0, wire.size());
    }

    @Test
    public void allServicesAloneAndWithData() {
        Set<String> allowed = specified();
        String[] tails = {"", "0", "00", "0C", "FF", "000", "0000", "0200", "0201", "F190", "FF00", "FFFFFF", "00000000"};
        for (int service = 0; service < 256; service++) {
            for (String tail : tails) {
                String c = hex(service) + tail;
                if (allowed.contains(c)) assertTrue(c, ObdGate.allowed(c));
                else refused(c);
            }
        }
    }

    /** Every text of up to six hex digits is about 17 million; four and fewer are tried completely. */
    @Test
    public void everyShortHexText() {
        Set<String> allowed = specified();
        for (int digits = 1; digits <= 4; digits++) {
            for (int v = 0; v < 1 << 4 * digits; v++) {
                String c = String.format(Locale.ROOT, "%0" + digits + "X", v);
                assertEquals(c, allowed.contains(c), ObdGate.allowed(c));
            }
        }
        // Six digits: every service and number with the frames around the only allowed one.
        for (int v = 0; v < 1 << 16; v++) {
            for (int frame : new int[]{0, 1, 0x10, 0xFF}) {
                String c = String.format(Locale.ROOT, "%04X%02X", v, frame);
                assertEquals(c, allowed.contains(c), ObdGate.allowed(c));
            }
        }
    }

    /** Every AT command of up to two further characters. */
    @Test
    public void everyShortAdapterCommand() {
        Set<String> found = new TreeSet<>();
        for (char a = 0; a < 128; a++) {
            if (ObdGate.allowed("AT" + a)) found.add("AT" + a);
            for (char b = 0; b < 128; b++) {
                if (ObdGate.allowed("AT" + a + b)) found.add("AT" + a + b);
            }
        }
        assertEquals(new TreeSet<>(Arrays.asList("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATM0", "ATRV")), found);
    }

    @Test
    public void dangerousAdapterCommands() {
        for (String c : new String[]{"AT", "ATD", "ATWS", "ATMA", "ATMR10", "ATMT10", "ATBD", "ATSH7E0", "ATSH7DF",
                "ATSH", "ATCRA", "ATCF7E8", "ATCM7FF", "ATFCSH", "ATFCSM1", "ATFCSD", "ATCAF0", "ATCAF1", "ATCFC0", "ATPP",
                "ATPPS", "ATPP0C", "ATPPFF", "ATSD55", "AT@3", "AT@1", "ATM1", "ATSP0", "ATSP6", "ATTP6", "ATTPA6",
                "ATSW01", "ATSW92", "ATWM", "ATR0", "ATR1", "ATE1", "ATAL", "ATV1", "ATCEA", "ATCP18", "ATBRD23",
                "ATIB10", "ATIIA", "ATSI", "ATFI", "ATLP", "ATCV", "ATKW0", "ATTA", "ATSR", "ATRTR", "ATCSM0",
                "STPX", "STP", "STI", "STM", "VTI", "ELM"}) {
            refused(c);
        }
    }

    @Test
    public void namedDiagnosticServices() {
        for (int s : new int[]{0x04, 0x05, 0x06, 0x08, 0x10, 0x11, 0x14, 0x19, 0x22, 0x23, 0x27, 0x28, 0x2A, 0x2C, 0x2E,
                0x2F, 0x31, 0x34, 0x35, 0x36, 0x37, 0x3B, 0x3D, 0x3E, 0x85, 0x86, 0x87}) {
            refused(hex(s));
            for (int i = 0; i < 256; i++) refused(hex(s) + hex(i));
        }
    }

    @Test
    public void spacingAndLineBreaks() {
        for (String good : specified()) {
            for (String space : new String[]{" ", "\r", "\n", "\t", "\0", ">", ";", "\u00A0", "\u2028", "\uFEFF"}) {
                refused(space + good);
                refused(good + space);
                refused(good.substring(0, 1) + space + good.substring(1));
            }
        }
        refused("01 0C");
        refused("0 3");
    }

    @Test
    public void wrongCase() {
        for (String good : specified()) {
            String lower = good.toLowerCase(Locale.ROOT);
            if (!lower.equals(good)) refused(lower);
        }
        refused("0a");
        refused("010c");
        refused("010cC".substring(0, 4));
        refused("Atz");
    }

    @Test
    public void joinedCommands() {
        List<String> some = Arrays.asList("ATZ", "ATRV", "03", "04", "07", "0A", "010C", "0902", "020C00", "14FF00");
        for (String a : some) {
            for (String b : some) {
                for (String glue : new String[]{"\r", "\n", "\r\n", " ", ";", ","}) refused(a + glue + b);
            }
        }
        refused("010C0D");
        refused("010C1");
        refused("01000104");
        refused("0304");
        refused("ATZ04");
    }

    @Test
    public void unicodeLookAlikes() {
        // Full-width, Arabic, Devanagari digits, Cyrillic and Greek capitals, combining marks, surrogates.
        for (String c : new String[]{"\uFF10\uFF13", "\u0660\u0663", "\u0966\u0969", "0\uFF13", "01\uFF10C", "010\u0421",
                "0\u0410", "0\u0391", "\u0410TZ", "AT\u0396", "03\u0301", "\u202E03", "010\uD83D", "\uD83D\uDE00",
                "01\u0130C", "010\u0000", "0\u01033"}) {
            refused(c);
        }
        for (char x = 128; x < Character.MAX_VALUE; x++) {
            if (ObdGate.allowed("0" + x) || ObdGate.allowed("010" + x) || ObdGate.allowed("AT" + x)
                    || ObdGate.allowed("01" + x + "0") || ObdGate.allowed("020" + x + "00")) {
                fail("allowed character " + (int) x);
            }
        }
    }

    @Test
    public void emptyAndVeryLong() {
        // An empty line would make the adapter repeat its last command.
        refused("");
        refused(null);
        char[] many = new char[5_000_000];
        Arrays.fill(many, '0');
        refused(new String(many));
        refused("010C" + new String(many));
        refused("ATZ" + new String(many, 0, 100));
    }

    @Test
    public void writesTheCommandAndOneCarriageReturn() throws IOException {
        for (String good : specified()) {
            wire.reset();
            gate.send(good);
            assertEquals(good + "\r", new String(wire.toByteArray(), StandardCharsets.US_ASCII));
        }
    }
}
