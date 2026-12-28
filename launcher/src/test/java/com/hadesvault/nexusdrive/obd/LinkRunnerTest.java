/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.obd.PollScheduler.Rate;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LinkRunnerTest {
    private long now = 1000;
    private final List<Long> pauses = new ArrayList<>();
    private final LinkRunner.Clock clock = new LinkRunner.Clock() {
        @Override
        public long now() {
            return now;
        }

        @Override
        public void waitOn(Object lock, long ms) {
            pauses.add(ms);
            now += ms;
        }
    };
    private final LinkBoard board = new LinkBoard();
    private final List<Phase> phases = new ArrayList<>();
    private final List<Throwable> faults = new ArrayList<>();
    private LinkRunner runner;

    private LinkRunner runner(LinkRunner.Connector c) {
        runner = new LinkRunner(c, board, clock, () -> {
            Phase p = board.phase();
            if (phases.isEmpty() || phases.get(phases.size() - 1) != p) phases.add(p);
        }, faults::add);
        runner.plan(Arrays.asList(Metric.ENGINE_SPEED, Metric.COOLANT, Metric.BATTERY, Metric.LOAD), null, Rate.WIDGET);
        return runner;
    }

    /** Each command takes 50 ms; after so many commands the link is stopped. */
    private void limit(FakeAdapter a, int most) {
        a.each = () -> {
            now += 50;
            if (a.commands.size() >= most) runner.stop();
        };
    }

    @Test
    public void connectsAndReads() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 40);
        double[] seen = new double[4];
        runner(() -> a);
        a.special = c -> {
            if (a.commands.size() == 39) {
                seen[0] = board.value(Metric.ENGINE_SPEED, now);
                seen[1] = board.value(Metric.COOLANT, now);
                seen[2] = board.value(Metric.BATTERY, now);
                seen[3] = board.value(Metric.LOAD, now);
            }
            return null;
        };
        runner.run();
        assertEquals(Arrays.asList(Phase.CONNECTING, Phase.WAITING_CAR, Phase.CONNECTED, Phase.OFF), phases);
        assertEquals(1726, seen[0], 0);
        assertEquals(90, seen[1], 0);
        assertEquals(12.4, seen[2], 0);
        assertEquals(50.2, seen[3], 0.01);
        assertEquals(Protocol.CAN_SHORT, board.protocol());
        assertTrue(a.closed);
        assertTrue(faults.isEmpty());
        // Set-up comes first and in this order.
        assertEquals(Arrays.asList("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATM0", "ATAT1", "ATSW00", "ATTP0", "ATRV",
                "0100", "ATDPN", "0120", "0140"), a.commands.subList(0, 14));
        // The small widget only asks for its own values.
        for (String c : a.commands.subList(14, a.commands.size())) {
            assertTrue(c, Arrays.asList("010C", "0105", "ATRV", "0104").contains(c));
        }
    }

    @Test
    public void dashboardReadsEverythingOffered() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 60);
        runner(() -> a).plan(Collections.emptyList(), Metric.ENGINE_SPEED, Rate.DASHBOARD);
        runner.run();
        assertTrue(a.commands.containsAll(Arrays.asList("0104", "0105", "010C", "010D", "ATRV")));
        assertTrue(board.metrics().contains(Metric.ENGINE_SPEED));
        assertFalse("not reported by this car", a.commands.contains("015C"));
        assertTrue(board.history(0, new long[History.SIZE], new float[History.SIZE]) > 3);
    }

    @Test
    public void everythingSentPassesTheGate() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 200);
        runner(() -> a).plan(Collections.emptyList(), null, Rate.DASHBOARD);
        for (LinkRunner.Task t : LinkRunner.Task.values()) runner.request(t);
        runner.run();
        for (String c : a.commands) assertTrue(c, ObdGate.allowed(c));
    }

    @Test
    public void tasks() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 40);
        runner(() -> a);
        for (LinkRunner.Task t : LinkRunner.Task.values()) runner.request(t);
        assertTrue(runner.waiting(LinkRunner.Task.FAULTS));
        runner.run();
        assertFalse(runner.waiting(LinkRunner.Task.FAULTS));
        assertEquals(Collections.singletonList("P0301"), board.stored().codes);
        assertTrue(board.pending().codes.isEmpty());
        assertEquals(FaultCodes.Result.NOT_OFFERED, board.permanent().result);
        assertNotNull(board.readiness());
        assertEquals("1HGCM82633A004352", board.vehicleId());
        board.forgetVehicleId();
        assertNull(board.vehicleId());
    }

    @Test
    public void cancelledVehicleNumberIsNotKept() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 40);
        runner(() -> a).request(LinkRunner.Task.VEHICLE_ID);
        a.special = c -> {
            if (c.equals("0902")) runner.cancel(LinkRunner.Task.VEHICLE_ID);
            return null;
        };
        runner.run();
        assertTrue(a.commands.contains("0902"));
        assertNull(board.vehicleId());
        assertFalse(board.vehicleIdAsked());
    }

    @Test
    public void ignitionOff() {
        FakeAdapter a = new FakeAdapter();
        a.answers.put("0100", "SEARCHING...\rUNABLE TO CONNECT\r\r>");
        limit(a, 20);
        runner(() -> a).run();
        assertEquals(Arrays.asList(Phase.CONNECTING, Phase.WAITING_CAR, Phase.OFF), phases);
        assertEquals(1, Collections.frequency(a.commands, "ATZ"));
        assertEquals(Arrays.asList(3000L, 5000L, 10_000L, 20_000L), pauses.subList(0, 4));
    }

    @Test
    public void carFallsSilent() {
        FakeAdapter a = new FakeAdapter();
        limit(a, 60);
        a.special = c -> a.commands.size() > 30 && c.startsWith("01") ? "NO DATA\r\r>" : null;
        runner(() -> a).run();
        assertEquals(Arrays.asList(Phase.CONNECTING, Phase.WAITING_CAR, Phase.CONNECTED, Phase.WAITING_CAR, Phase.OFF),
                phases);
        assertTrue(Double.isNaN(board.value(Metric.ENGINE_SPEED, now)));
    }

    @Test
    public void adapterOutOfReach() {
        int[] tries = new int[1];
        runner(() -> {
            FakeAdapter a = new FakeAdapter();
            a.refuse = new IOException("no");
            if (++tries[0] == 8) runner.stop();
            return a;
        }).run();
        assertEquals(Arrays.asList(2000L, 5000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L), pauses);
        assertEquals(7, board.drops());
        assertEquals(Arrays.asList(Phase.CONNECTING, Phase.RETRY, Phase.CONNECTING), phases.subList(0, 3));
    }

    @Test
    public void missingPermissionIsShown() {
        int[] tries = new int[1];
        runner(() -> {
            if (++tries[0] == 3) runner.stop();
            throw new SetupException(Phase.NO_PERMISSION);
        }).run();
        assertTrue(phases.contains(Phase.NO_PERMISSION));
        assertEquals(Arrays.asList(5000L, 5000L), pauses);
    }

    @Test
    public void lineBreaksAndComesBack() {
        List<FakeAdapter> all = new ArrayList<>();
        runner(() -> {
            FakeAdapter a = new FakeAdapter();
            boolean first = all.isEmpty();
            all.add(a);
            a.each = () -> {
                now += 50;
                // An empty answer reads as the end of the line.
                if (first && a.commands.size() == 25) a.special = c -> "";
                if (!first && a.commands.size() == 25) runner.stop();
            };
            return a;
        }).run();
        assertEquals(2, all.size());
        assertTrue(all.get(0).closed && all.get(1).closed);
        assertEquals(Arrays.asList(Phase.CONNECTING, Phase.WAITING_CAR, Phase.CONNECTED, Phase.RETRY, Phase.CONNECTING,
                Phase.WAITING_CAR, Phase.CONNECTED, Phase.OFF), phases);
    }

    @Test
    public void restartOfTheAdapterStartsAgain() {
        List<FakeAdapter> all = new ArrayList<>();
        runner(() -> {
            FakeAdapter a = new FakeAdapter();
            if (!all.isEmpty()) runner.stop();
            all.add(a);
            a.special = c -> a.commands.size() == 20 ? "\r\rELM327 v1.5\r\r>" : null;
            a.each = () -> now += 50;
            return a;
        }).run();
        assertEquals(20, all.get(0).commands.size());
        assertEquals(2, all.size());
    }

    @Test
    public void notAnAdapter() {
        FakeAdapter a = new FakeAdapter();
        a.special = c -> "hello>";
        a.each = () -> {
            if (a.commands.size() == 4) runner.stop();
        };
        runner(() -> a).run();
        assertEquals(Arrays.asList("ATZ", "ATE0", "ATE0", "ATE0"), a.commands);
        assertTrue(a.closed);
    }

    @Test
    public void copyThatKnowsLittle() {
        FakeAdapter a = new FakeAdapter();
        for (String c : new String[]{"ATS0", "ATH1", "ATM0", "ATAT1", "ATSW00", "ATTP0", "ATDPN", "ATRV"}) {
            a.answers.put(c, "?\r\r>");
        }
        a.answers.put("0100", "41 00 18 3B 80 00 \r\r>");
        a.answers.put("010C", "41 0C 1A F8 \r\r>");
        limit(a, 30);
        double[] seen = {Double.NaN};
        runner(() -> a);
        a.special = c -> {
            if (a.commands.size() == 29) seen[0] = board.value(Metric.ENGINE_SPEED, now);
            return null;
        };
        runner.run();
        assertEquals(1726, seen[0], 0);
        assertTrue(Double.isNaN(board.value(Metric.BATTERY, now)));
    }

    @Test
    public void leftoversAreNotTakenForAnswers() {
        FakeAdapter a = new FakeAdapter();
        a.say("7E803410DFF\r\r>7E803410DFF\r\r>");
        limit(a, 30);
        runner(() -> a).run();
        assertTrue(phases.contains(Phase.CONNECTED));
        assertTrue(Double.isNaN(board.value(Metric.SPEED, now)));
    }

    @Test
    public void endlessAnswerIsCutOff() {
        FakeAdapter a = new FakeAdapter();
        a.special = c -> {
            if (!c.equals("0100")) return null;
            char[] many = new char[100_000];
            Arrays.fill(many, 'A');
            runner.stop();
            return new String(many);
        };
        runner(() -> a).run();
        assertTrue(a.closed);
        assertEquals(1, board.drops());
    }

    @Test
    public void hangingStepIsNoticed() {
        FakeAdapter a = new FakeAdapter();
        Connection[] seen = new Connection[2];
        a.special = c -> {
            if (c.equals("0100")) {
                seen[0] = runner.stalled();
                now += 31_000;
                seen[1] = runner.stalled();
                runner.stop();
            }
            return null;
        };
        runner(() -> a).run();
        assertNull(seen[0]);
        assertSame(a, seen[1]);
        assertNull(runner.stalled());
    }

    @Test
    public void unexpectedFaultIsReportedAndTheLinkGoesOn() {
        int[] tries = new int[1];
        runner(() -> {
            if (++tries[0] == 2) runner.stop();
            throw new IllegalStateException("test");
        }).run();
        assertEquals(2, faults.size());
        assertEquals(2, tries[0]);
        assertEquals(Phase.OFF, board.phase());
    }

    @Test
    public void stoppedBeforeItStarts() {
        runner(() -> {
            throw new AssertionError("must not connect");
        }).stop();
        runner.run();
        assertEquals(Phase.OFF, board.phase());
    }
}
