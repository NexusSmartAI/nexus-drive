/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** One of the three lists of fault codes, as read from the car. */
final class FaultCodes {
    enum Result {
        /** The list is complete. It may be empty. */
        READ,
        /** The car does not offer this list. */
        NOT_OFFERED,
        /** No usable answer. This does not mean that there are no codes. */
        NO_ANSWER
    }

    final Result result;
    final List<String> codes;

    private FaultCodes(Result result, Set<String> codes) {
        this.result = result;
        this.codes = Collections.unmodifiableList(new ArrayList<>(codes));
    }

    /** Reads the answer to service 03, 07 or 0A. A damaged answer is never shown as a complete list. */
    static FaultCodes of(Reply reply) {
        Set<String> codes = new LinkedHashSet<>();
        if (reply.status == Reply.Status.REFUSED) return new FaultCodes(Result.NOT_OFFERED, codes);
        if (!reply.ok() || reply.damaged) return new FaultCodes(Result.NO_ANSWER, codes);
        for (Reply.Message m : reply.messages) {
            // On CAN a count follows the service byte, so the length is even. Older lines: only pairs, padded with 0.
            boolean counted = m.length() % 2 == 0;
            int from = counted ? 2 : 1;
            int end = counted ? from + 2 * m.at(1) : m.length();
            if (end > m.length() || reply.protocol.can() && !counted) {
                return new FaultCodes(Result.NO_ANSWER, Collections.emptySet());
            }
            for (int i = from; i + 1 < end; i += 2) {
                if (m.at(i) != 0 || m.at(i + 1) != 0) codes.add(name(m.at(i), m.at(i + 1)));
            }
        }
        return new FaultCodes(Result.READ, codes);
    }

    /** Two bytes as the usual five characters, for example P0301. */
    static String name(int a, int b) {
        return "PCBU".charAt(a >> 6 & 3) + String.valueOf(a >> 4 & 3)
                + Character.toUpperCase(Character.forDigit(a & 15, 16))
                + Character.toUpperCase(Character.forDigit(b >> 4 & 15, 16))
                + Character.toUpperCase(Character.forDigit(b & 15, 16));
    }

    /** True when the meaning is fixed by the standard, false when each car maker has its own. */
    static boolean generic(String code) {
        char group = code.charAt(1);
        if (code.charAt(0) == 'P') return group == '0' || group == '2' || group == '3' && code.charAt(2) >= '4';
        return group == '0';
    }
}
