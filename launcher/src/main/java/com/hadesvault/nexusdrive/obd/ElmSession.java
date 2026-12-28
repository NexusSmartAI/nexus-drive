/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The conversation with an ELM327 or a copy of it: one command, then its answer up to the prompt. One thread. */
final class ElmSession {
    /** Time limits. When one passes, the watch closes the line and the blocked read ends with an IOException. */
    interface Watch {
        void arm(long limitMs);

        void disarm();

        void pause(long ms) throws InterruptedException;
    }

    private static final int MAX_ANSWER = 16 * 1024;
    private static final long RESET_MS = 6000;
    private static final long SETUP_MS = 4000;
    /** The first question makes the adapter try all protocols. */
    private static final long SEARCH_MS = 30_000;
    private static final long ASK_MS = 8000;
    private static final Pattern VOLTAGE = Pattern.compile("(?<![0-9.])([0-9]{1,2}(?:\\.[0-9]{1,2})?)\\s*V?\\s*$");

    private final ObdGate gate;
    private final InputStream in;
    private final Watch watch;
    private final byte[] buffer = new byte[256];
    private Protocol protocol = Protocol.UNKNOWN;
    private boolean headers;
    private String hello = "";

    ElmSession(ObdGate gate, InputStream in, Watch watch) {
        this.gate = gate;
        this.in = in;
        this.watch = watch;
    }

    Protocol protocol() {
        return protocol;
    }

    /** The greeting of the adapter with its version. */
    String hello() {
        return hello;
    }

    /** Restarts the adapter and sets it up. Throws when the other side does not behave like an ELM327. */
    void start() throws IOException, InterruptedException {
        hello = exchange("ATZ", RESET_MS);
        // A prompt left over from before came first: the real greeting is still on its way.
        if (hello.trim().isEmpty()) resync(1000);
        boolean answers = false;
        for (int i = 0; i < 3 && !answers; i++) {
            answers = accepted(exchange("ATE0", SETUP_MS));
            if (!answers) resync(500);
        }
        if (!answers) throw new IOException("not an adapter");
        // Copies do not know every command. All of these are optional.
        exchange("ATL0", SETUP_MS);
        exchange("ATS0", SETUP_MS);
        headers = accepted(exchange("ATH1", SETUP_MS));
        exchange("ATM0", SETUP_MS);
        exchange("ATAT1", SETUP_MS);
        exchange("ATSW00", SETUP_MS);
        exchange("ATTP0", SETUP_MS);
    }

    /** Looks for the car: finds the protocol and asks for the first list of supported values. */
    Reply findCar() throws IOException, InterruptedException {
        protocol = Protocol.UNKNOWN;
        String raw = exchange("0100", SEARCH_MS);
        Reply first = checked(ReplyParser.parse(raw, "0100", protocol, headers));
        if (!first.ok()) return first;
        protocol = Protocol.fromNumber(exchange("ATDPN", SETUP_MS));
        // Read again, now that the form of the lines is known.
        return checked(ReplyParser.parse(raw, "0100", protocol, headers));
    }

    /** Asks the car one question. */
    Reply ask(String command) throws IOException, InterruptedException {
        return checked(ReplyParser.parse(exchange(command, ASK_MS), command, protocol, headers));
    }

    /** @return volts at the plug, or NaN */
    double voltage() throws IOException {
        return voltage(exchange("ATRV", SETUP_MS));
    }

    static double voltage(String reply) {
        String[] lines = reply.trim().split("[\r\n]+");
        Matcher m = VOLTAGE.matcher(lines[lines.length - 1]);
        if (!m.find()) return Double.NaN;
        double v = Double.parseDouble(m.group(1));
        // Copies without a measuring line report 0 or nonsense.
        return v >= 5 && v <= 32 ? v : Double.NaN;
    }

    private Reply checked(Reply r) throws IOException, InterruptedException {
        // After a restart the adapter has forgotten its settings: begin again.
        if (r.status == Reply.Status.RESTARTED) throw new IOException("adapter restarted");
        // Perhaps the answer to an earlier question: let the rest arrive and forget it.
        if (r.status == Reply.Status.GARBAGE) resync(300);
        return r;
    }

    private static boolean accepted(String reply) {
        return reply.contains("OK");
    }

    private void resync(long ms) throws IOException, InterruptedException {
        watch.pause(ms);
        drain();
    }

    /** Throws away what has arrived without being asked for. */
    private void drain() throws IOException {
        int left = MAX_ANSWER;
        while (in.available() > 0) {
            int n = in.read(buffer, 0, Math.min(buffer.length, in.available()));
            if (n < 0) throw new EOFException();
            left -= n;
            if (left < 0) throw new IOException("adapter does not stop sending");
        }
    }

    private String exchange(String command, long limitMs) throws IOException {
        watch.arm(limitMs);
        try {
            drain();
            gate.send(command);
            StringBuilder answer = new StringBuilder(64);
            while (true) {
                int n = in.read(buffer);
                if (n < 0) throw new EOFException();
                for (int i = 0; i < n; i++) {
                    char c = (char) (buffer[i] & 0xFF);
                    if (c == '>') return answer.toString();
                    // Some versions slip zero bytes in; the manual says to ignore them.
                    if (c != 0) answer.append(c);
                }
                if (answer.length() > MAX_ANSWER) throw new IOException("answer too long");
            }
        } finally {
            watch.disarm();
        }
    }
}
