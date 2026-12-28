/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Locale;

/** Builds adapter answers for tests. */
final class Lines {
    private Lines() {
    }

    static byte[] bytes(String hex) {
        String s = hex.replace(" ", "");
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return out;
    }

    /** An ISO 9141 or KWP line with its check byte. */
    static String sum(String hex) {
        int s = 0;
        for (byte b : bytes(hex)) s += b;
        return hex + String.format(Locale.ROOT, "%02X", s & 0xFF);
    }

    /** A J1850 line with its check byte. */
    static String crc(String hex) {
        byte[] d = bytes(hex);
        return hex + String.format(Locale.ROOT, "%02X", ReplyParser.crc(d, d.length));
    }

    static Reply can(String command, String raw) {
        return ReplyParser.parse(raw, command, Protocol.CAN_SHORT, true);
    }
}
