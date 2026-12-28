/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Locale;

/** How the car talks, as far as it matters for reading the replies. */
enum Protocol {
    UNKNOWN, J1850_PWM("pwm"), J1850_VPW("vpw"), ISO_9141("iso"), KWP("kwp"),
    CAN_SHORT("can_short"), CAN_LONG("can_long"),
    /** Something else than OBD on cars, for example the truck protocol J1939. */
    OTHER("other");

    /** For diagnostics. */
    final String code;

    Protocol() {
        this("unknown");
    }

    Protocol(String code) {
        this.code = code;
    }

    boolean can() {
        return this == CAN_SHORT || this == CAN_LONG;
    }

    /** Reads the answer to ATDPN: one digit, with an A before it when found automatically. */
    static Protocol fromNumber(String reply) {
        String s = reply.toUpperCase(Locale.ROOT).replaceAll("[^0-9A-Z?]", "");
        if (s.startsWith("ATDPN")) s = s.substring(5);
        if (s.length() == 2 && s.charAt(0) == 'A') s = s.substring(1);
        switch (s) {
            case "1": return J1850_PWM;
            case "2": return J1850_VPW;
            case "3": return ISO_9141;
            case "4":
            case "5": return KWP;
            case "6":
            case "8": return CAN_SHORT;
            case "7":
            case "9": return CAN_LONG;
            case "A":
            case "B":
            case "C": return OTHER;
            default: return UNKNOWN;
        }
    }
}
