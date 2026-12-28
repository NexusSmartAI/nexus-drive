/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** An adapter in memory: answers each command at once with a prepared text. */
final class FakeAdapter implements Connection {
    final List<String> commands = new ArrayList<>();
    final Map<String, String> answers = new HashMap<>();
    /** Overrides the prepared answers when it gives something else than null. */
    Function<String, String> special = c -> null;
    /** Called for each command, before the answer. */
    Runnable each = () -> { };
    IOException refuse;
    boolean closed;
    private final StringBuilder waiting = new StringBuilder();

    FakeAdapter() {
        answers.put("ATZ", "\r\rELM327 v1.5\r\r>");
        for (String c : new String[]{"ATE0", "ATL0", "ATS0", "ATH1", "ATM0", "ATAT1", "ATSW00", "ATTP0"}) {
            answers.put(c, "OK\r\r>");
        }
        answers.put("ATRV", "12.4V\r\r>");
        answers.put("ATDPN", "A6\r\r>");
        answers.put("0100", "SEARCHING...\r7E8064100183B8001\r\r>");
        answers.put("0120", "7E8064120000200 01\r\r>".replace(" ", ""));
        answers.put("0140", "7E8064140000000 00\r\r>".replace(" ", ""));
        answers.put("0104", "7E803410480\r\r>");
        answers.put("0105", "7E803410582\r\r>");
        answers.put("010C", "7E804410C1AF8\r\r>");
        answers.put("0101", "7E8064101000000 00\r\r>".replace(" ", ""));
        answers.put("03", "7E80443010301\r\r>");
        answers.put("07", "7E8024700\r\r>");
        answers.put("0A", "7E8037F0A11\r\r>");
        answers.put("0902", "7E8101449020131 4847\r7E821434D3832363333\r7E82241303034333532\r\r>".replace(" ", ""));
    }

    /** Something the adapter says without being asked. */
    void say(String text) {
        waiting.append(text);
    }

    @Override
    public void connect() throws IOException {
        if (refuse != null) throw refuse;
    }

    @Override
    public ObdGate gate() {
        return new ObdGate(new ByteArrayOutputStream() {
            @Override
            public void flush() {
                String sent = new String(toByteArray(), StandardCharsets.US_ASCII);
                reset();
                if (!sent.endsWith("\r")) throw new AssertionError("no end of line");
                String command = sent.substring(0, sent.length() - 1);
                commands.add(command);
                each.run();
                String answer = special.apply(command);
                waiting.append(answer != null ? answer : answers.getOrDefault(command, "NO DATA\r\r>"));
            }
        });
    }

    @Override
    public InputStream input() {
        return new InputStream() {
            @Override
            public int available() {
                return waiting.length();
            }

            @Override
            public int read() {
                throw new AssertionError("reads single bytes");
            }

            /** Gives at most seven bytes at once, so that answers arrive in pieces. An empty line counts as broken. */
            @Override
            public int read(byte[] to, int from, int count) {
                if (closed || waiting.length() == 0) return -1;
                int n = Math.min(Math.min(count, 7), waiting.length());
                for (int i = 0; i < n; i++) to[from + i] = (byte) waiting.charAt(i);
                waiting.delete(0, n);
                return n;
            }
        };
    }

    @Override
    public void close() {
        closed = true;
    }
}
