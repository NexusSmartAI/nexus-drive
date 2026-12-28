/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongSupplier;

/** What adapter and car tell about themselves. Uses only questions of the reading services 01 and 09. */
final class CarFacts {
    private static final int LONGEST_TEXT = 80;

    private final ElmSession session;
    private final LongSupplier millis;
    private final Map<String, Object> times = new LinkedHashMap<>();

    private CarFacts(ElmSession session, LongSupplier millis) {
        this.session = session;
        this.millis = millis;
    }

    static Map<String, Object> read(ElmSession session, LongSupplier millis) throws IOException, InterruptedException {
        return new CarFacts(session, millis).read();
    }

    private Map<String, Object> read() throws IOException, InterruptedException {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("adapter", plain(session.hello()));
        out.put("protocol", session.protocol().code);
        PidSet pids = new PidSet();
        for (int block = 0; block >= 0; block = pids.blockAfter(block)) {
            if (!pids.add(block, ask(PidSet.command(block)))) break;
        }
        List<String> offered = new ArrayList<>();
        for (int pid = 1; pid < 256; pid++) if (pids.has(pid)) offered.add(String.format(Locale.ROOT, "%02X", pid));
        out.put("values", offered);
        out.put("calibration", texts(ask("0904")));
        out.put("units", texts(ask("090A")));
        out.put("vehicle_type", vehicleType(VehicleId.of(ask("0902"))));
        out.put("answer_ms", times);
        return out;
    }

    private Reply ask(String command) throws IOException, InterruptedException {
        long asked = millis.getAsLong();
        Reply reply = session.ask(command);
        times.put(command, millis.getAsLong() - asked);
        return reply;
    }

    /** One text for each control unit that has answered. */
    static List<String> texts(Reply reply) {
        Map<Integer, StringBuilder> units = new LinkedHashMap<>();
        for (Reply.Message m : reply.messages) {
            StringBuilder b = units.computeIfAbsent(m.ecu, k -> new StringBuilder());
            for (int i = 3; i < m.length(); i++) b.append((char) m.at(i));
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<Integer, StringBuilder> e : units.entrySet()) {
            out.add(String.format(Locale.ROOT, "%X: %s", e.getKey(), plain(e.getValue().toString())));
        }
        return out;
    }

    private static String plain(String text) {
        String s = text.replaceAll("[^!-~]+", " ").trim();
        return s.length() > LONGEST_TEXT ? s.substring(0, LONGEST_TEXT) : s;
    }

    /** Maker and model out of the vehicle number, never its serial part. */
    static String vehicleType(String id) {
        if (id == null) return "unknown";
        // A Japanese chassis number has the model before the dash.
        int dash = id.indexOf('-');
        if (dash >= 0) return id.substring(0, Math.min(dash, 8));
        return id.substring(0, id.length() == 17 ? 8 : 3);
    }
}
