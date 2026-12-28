/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** Which numbers of a service the car says it can answer. The car reports them in blocks of 32. */
final class PidSet {
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();
    static final int LAST_BLOCK = 0xE0;

    private final BitSet bits = new BitSet(256);

    static String command(int pid) {
        return "01" + HEX[pid >> 4 & 15] + HEX[pid & 15];
    }

    /**
     * Takes the answer to 0100, 0120 and so on, from all control units.
     *
     * @return true when at least one of them held a usable list
     */
    boolean add(int block, Reply reply) {
        boolean any = false;
        for (Reply.Message m : reply.messages) {
            if (m.length() < 6 || m.at(0) != 0x41 || m.at(1) != block) continue;
            any = true;
            for (int i = 0; i < 32; i++) {
                if ((m.at(2 + i / 8) >> (7 - i % 8) & 1) != 0) bits.set(block + 1 + i);
            }
        }
        return any;
    }

    boolean has(int pid) {
        return pid >= 0 && bits.get(pid);
    }

    /** The next block to ask for after this one, or -1. */
    int blockAfter(int block) {
        int next = block + 0x20;
        return next <= LAST_BLOCK && bits.get(next) ? next : -1;
    }

    /** The values this app can show for this car, always with the adapter's own one. */
    List<Metric> metrics() {
        List<Metric> out = new ArrayList<>();
        for (Metric m : Metric.values()) {
            if (m.fromAdapter() || has(m.pid)) out.add(m);
        }
        return out;
    }
}
