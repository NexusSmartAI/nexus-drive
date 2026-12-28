/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** What the link knows now. Written by the link's thread, read by the screens. Kept in memory only. */
final class LinkBoard {
    private final double[] values = new double[Metric.values().length];
    private final long[] times = new long[values.length];
    private final History history = new History();
    private Metric focus;
    private Phase phase = Phase.OFF;
    private Protocol protocol = Protocol.UNKNOWN;
    private List<Metric> metrics = Collections.emptyList();
    private long keepMs = 15_000;

    private FaultCodes stored;
    private FaultCodes pending;
    private FaultCodes permanent;
    private Readiness readiness;
    private boolean readinessAsked;
    private String vehicleId;
    private boolean vehicleIdAsked;
    private Map<String, Object> facts;

    // For diagnostics.
    private long answers;
    private long misses;
    private long drops;

    LinkBoard() {
        Arrays.fill(values, Double.NaN);
    }

    synchronized Phase phase() {
        return phase;
    }

    /** Values belong to a working connection: without one they are gone, so that nothing old is shown. */
    synchronized void phase(Phase next) {
        if (next != Phase.CONNECTED) {
            for (Metric m : Metric.values()) {
                if (next != Phase.WAITING_CAR || !m.fromAdapter()) values[m.ordinal()] = Double.NaN;
            }
        }
        phase = next;
    }

    synchronized void car(Protocol protocol, List<Metric> metrics) {
        this.protocol = protocol;
        this.metrics = Collections.unmodifiableList(metrics);
    }

    synchronized Protocol protocol() {
        return protocol;
    }

    /** What the car offers; empty until it has answered once. */
    synchronized List<Metric> metrics() {
        return metrics;
    }

    /** @param ms after this time a value that was not read again counts as unknown */
    synchronized void keep(long ms) {
        keepMs = ms;
    }

    synchronized void value(Metric m, double value, long now) {
        values[m.ordinal()] = value;
        times[m.ordinal()] = now;
        if (Double.isNaN(value)) {
            misses++;
        } else {
            answers++;
            if (m == focus) history.add(now, value);
        }
    }

    /** NaN when unknown or too old. */
    synchronized double value(Metric m, long now) {
        return now - times[m.ordinal()] > keepMs ? Double.NaN : values[m.ordinal()];
    }

    /** The value whose history is collected, or null. */
    synchronized void focus(Metric m) {
        if (m == focus) return;
        focus = m;
        history.clear();
    }

    synchronized int history(long since, long[] times, float[] values) {
        return history.copy(since, times, values);
    }

    synchronized void faults(FaultCodes stored, FaultCodes pending, FaultCodes permanent) {
        this.stored = stored;
        this.pending = pending;
        this.permanent = permanent;
    }

    synchronized FaultCodes stored() {
        return stored;
    }

    synchronized FaultCodes pending() {
        return pending;
    }

    synchronized FaultCodes permanent() {
        return permanent;
    }

    synchronized void readiness(Readiness r) {
        readiness = r;
        readinessAsked = true;
    }

    synchronized Readiness readiness() {
        return readiness;
    }

    synchronized boolean readinessAsked() {
        return readinessAsked;
    }

    synchronized void vehicleId(String id) {
        vehicleId = id;
        vehicleIdAsked = true;
    }

    synchronized String vehicleId() {
        return vehicleId;
    }

    synchronized boolean vehicleIdAsked() {
        return vehicleIdAsked;
    }

    synchronized void forgetVehicleId() {
        vehicleId = null;
        vehicleIdAsked = false;
    }

    synchronized void facts(Map<String, Object> f) {
        facts = Collections.unmodifiableMap(f);
    }

    /** What the car has told about itself, or null. */
    synchronized Map<String, Object> facts() {
        return facts;
    }

    synchronized void dropped() {
        drops++;
    }

    synchronized long answers() {
        return answers;
    }

    synchronized long misses() {
        return misses;
    }

    synchronized long drops() {
        return drops;
    }
}
