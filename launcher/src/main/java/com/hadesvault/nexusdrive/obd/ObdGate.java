/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * The read-only gate, and the only class that may hold the adapter's OutputStream.
 *
 * Every byte on its way to the adapter passes send(). The list of what may pass is fixed in this file: there is no
 * setting, intent or file that can widen it. The match is exact: upper case, no spaces, one command, no line ends.
 */
final class ObdGate {
    /** Longest allowed command. Anything longer is refused before it is looked at. */
    private static final int LONGEST = 6;

    /** Commands for the adapter itself. None opens raw sending, sets a header or writes adapter memory. */
    private static final Set<String> SETUP = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "ATZ",      // restart the adapter
            "ATE0",     // no echo
            "ATL0",     // no line feeds
            "ATS0",     // no spaces
            "ATH1",     // show who has answered
            "ATM0",     // do not write the protocol into the adapter's memory
            "ATAT1",    // adaptive waiting time
            "ATSW00",   // no keep-alive messages to the car
            "ATTP0",    // find the protocol, without saving it
            "ATDPN",    // which protocol was found
            "ATRV")));  // voltage at the plug

    private final OutputStream out;

    ObdGate(OutputStream out) {
        this.out = out;
    }

    /**
     * Checks the command, adds the carriage return and sends it.
     *
     * @throws IllegalArgumentException if the command is not on the list; nothing is sent then
     */
    synchronized void send(String command) throws IOException {
        if (!allowed(command)) throw new IllegalArgumentException("refused by the read-only gate");
        out.write((command + '\r').getBytes(StandardCharsets.US_ASCII));
        out.flush();
    }

    /** True only for the adapter commands above and the reading services 01, 02, 03, 07, 09 and 0A of SAE J1979. */
    static boolean allowed(String command) {
        if (command == null || command.isEmpty() || command.length() > LONGEST) return false;
        if (SETUP.contains(command)) return true;
        switch (command.length()) {
            case 2:
                // Fault codes: stored, pending, permanent.
                return command.equals("03") || command.equals("07") || command.equals("0A");
            case 4:
                // Live value or vehicle information, with its one-byte number.
                return (command.startsWith("01") || command.startsWith("09")) && hexByte(command, 2);
            case 6:
                // Freeze frame value: only frame 00 exists by the standard.
                return command.startsWith("02") && hexByte(command, 2) && command.endsWith("00");
            default:
                return false;
        }
    }

    private static boolean hexByte(String s, int at) {
        return hexDigit(s.charAt(at)) && hexDigit(s.charAt(at + 1));
    }

    /** Not Character.digit(): that one accepts digits of other scripts too. */
    private static boolean hexDigit(char c) {
        return c >= '0' && c <= '9' || c >= 'A' && c <= 'F';
    }
}
