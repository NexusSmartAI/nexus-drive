/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

/**
 * Reads the vehicle identification number (service 09, number 02). Cars for the Japanese market often report a
 * shorter chassis number with a dash instead of the 17 characters; that is accepted too.
 */
final class VehicleId {
    private static final int LONGEST = 17;
    private static final int SHORTEST = 6;

    private VehicleId() {
    }

    /** @return the number, or null when the answer does not hold a plausible one */
    static String of(Reply reply) {
        if (!reply.ok() || reply.damaged) return null;
        int ecu = reply.messages.get(0).ecu;
        StringBuilder b = new StringBuilder();
        int part = 0;
        for (Reply.Message m : reply.messages) {
            if (m.ecu != ecu) continue;
            // CAN: one long message with the count 1. Older lines: messages numbered from 1, four characters each.
            if (m.length() < 4 || m.at(2) != ++part) return null;
            for (int i = 3; i < m.length(); i++) {
                int c = m.at(i);
                if (c == 0 || c == 0xFF || c == ' ') continue;
                boolean plain = c >= '0' && c <= '9' || c >= 'A' && c <= 'Z' || c == '-';
                if (!plain || b.length() == LONGEST) return null;
                b.append((char) c);
            }
        }
        return b.length() < SHORTEST ? null : b.toString();
    }
}
