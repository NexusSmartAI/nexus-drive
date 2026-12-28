/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.obd.PollScheduler.Rate;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class PolicyTest {
    /** Lets the scheduler run for a time with an adapter of the given speed. Returns the count of each value. */
    private static Map<Metric, Integer> run(PollScheduler s, long from, long length, long took) {
        Map<Metric, Integer> counts = new EnumMap<>(Metric.class);
        long now = from;
        while (now < from + length) {
            Metric m = s.next(now);
            if (m == null) {
                now += s.pause(now);
                continue;
            }
            now += took;
            s.answered(m, now, took);
            counts.merge(m, 1, Integer::sum);
        }
        return counts;
    }

    @Test
    public void quickValuesComeMoreOften() {
        PollScheduler s = new PollScheduler();
        s.plan(Arrays.asList(Metric.ENGINE_SPEED, Metric.COOLANT), null, Rate.DASHBOARD);
        Map<Metric, Integer> n = run(s, 0, 60_000, 50);
        assertTrue(n.toString(), n.get(Metric.ENGINE_SPEED) > 5 * n.get(Metric.COOLANT));
        assertTrue(n.get(Metric.COOLANT) >= 10);
    }

    @Test
    public void slowAdapterStarvesNothing() {
        PollScheduler s = new PollScheduler();
        List<Metric> all = Arrays.asList(Metric.values());
        s.plan(all, Metric.LOAD, Rate.DASHBOARD);
        Map<Metric, Integer> n = run(s, 0, 600_000, 400);
        for (Metric m : all) assertTrue(m + " " + n, n.getOrDefault(m, 0) >= 5);
        // Some time stays free for the adapter.
        assertTrue(n.values().stream().mapToInt(i -> i).sum() * 400 < 600_000 * 0.95);
    }

    @Test
    public void smallWidgetAsksLess() {
        PollScheduler s = new PollScheduler();
        List<Metric> four = Arrays.asList(Metric.ENGINE_SPEED, Metric.COOLANT, Metric.BATTERY, Metric.LOAD);
        s.plan(four, null, Rate.WIDGET);
        int small = run(s, 0, 60_000, 50).values().stream().mapToInt(i -> i).sum();
        s.plan(four, null, Rate.DASHBOARD);
        int full = run(s, 60_000, 60_000, 50).values().stream().mapToInt(i -> i).sum();
        assertTrue(small + " " + full, small * 2 < full);
    }

    @Test
    public void silentValueRests() {
        PollScheduler s = new PollScheduler();
        s.plan(Collections.singletonList(Metric.LOAD), null, Rate.DASHBOARD);
        long now = 0;
        for (int i = 0; i < PollScheduler.MISSES; i++) {
            now += 10_000;
            assertEquals(Metric.LOAD, s.next(now));
            s.missed(Metric.LOAD, now, 100);
        }
        assertNull(s.next(now + PollScheduler.REST_MS - 1));
        assertEquals(Metric.LOAD, s.next(now + PollScheduler.REST_MS));
    }

    @Test
    public void nothingWantedMeansALongPause() {
        PollScheduler s = new PollScheduler();
        s.plan(Collections.emptyList(), null, Rate.WIDGET);
        assertNull(s.next(0));
        assertEquals(5000, s.pause(0));
    }

    @Test
    public void pausesGrowAndStartAgain() {
        Backoff b = Backoff.adapter();
        long last = 0;
        for (int i = 0; i < 20; i++) {
            long p = b.next();
            assertTrue(p >= last && p <= 60_000);
            last = p;
        }
        assertEquals(60_000, last);
        b.reset();
        assertEquals(2000, b.next());
    }

    @Test
    public void onlyPrivateAddresses() {
        for (String good : new String[]{"192.168.0.10:35000", "10.0.0.1:1", "10.255.255.254:65535", "172.16.0.1:23",
                "172.31.255.1:23"}) {
            assertNotNull(good, AdapterAddress.wifi(good));
        }
        for (String bad : new String[]{"8.8.8.8:80", "172.15.0.1:23", "172.32.0.1:23", "192.169.0.1:23", "11.0.0.1:23",
                "127.0.0.1:23", "169.254.1.1:23", "0.0.0.0:23", "255.255.255.255:23", "192.168.0.255:23", "10.0.0.0:23",
                "192.168.0.10", "192.168.0.10:0", "192.168.0.10:65536", "192.168.0.010:23", "192.168.0.256:23",
                "192.168.0:23", "192.168.10:23", "3232235530:23", "0xC0.168.0.1:23", "adapter.local:23", "[fe80::1]:23",
                "192.168.0.10:35000 ", " 192.168.0.10:35000", "192.168.0.10:35000\n", "192.168.0.1\uFF10:35000",
                "192.168.0.10:35000/x", "8.8.8.8@192.168.0.1:1", "", "::1"}) {
            assertNull(bad, AdapterAddress.wifi(bad));
        }
        assertNull(AdapterAddress.wifi(null));
        AdapterAddress a = AdapterAddress.wifi("192.168.0.10:35000");
        assertEquals(35000, a.port);
        assertEquals((byte) 192, a.ip()[0]);
        a.ip()[0] = 8;
        assertEquals("the address cannot be changed later", (byte) 192, a.ip()[0]);
    }

    @Test
    public void bluetoothAddresses() {
        assertNotNull(AdapterAddress.bluetooth("00:11:22:33:44:55"));
        assertNull(AdapterAddress.bluetooth("00:1d:a5:68:98:8b"));
        assertNull(AdapterAddress.bluetooth("00:1D:A5:68:98"));
        assertNull(AdapterAddress.bluetooth(""));
    }

    @Test
    public void nothingIsChosenAtFirst() {
        Settings s = new Settings(new MemoryStore());
        assertNull(ObdKeys.address(s));
        s.set(ObdKeys.KIND, AdapterAddress.Kind.BLUETOOTH);
        assertNull(ObdKeys.address(s));
        s.set(ObdKeys.KIND, AdapterAddress.Kind.WIFI);
        assertNotNull(ObdKeys.address(s));
        s.set(ObdKeys.WIFI, "8.8.8.8:80");
        assertNull(ObdKeys.address(s));
    }

    @Test
    public void shownValues() {
        Settings s = new Settings(new MemoryStore());
        assertEquals(Arrays.asList(Metric.ENGINE_SPEED, Metric.COOLANT, Metric.BATTERY, Metric.LOAD), ObdKeys.shown(s));
        s.set(ObdKeys.SHOWN.get(0), Metric.COOLANT.id);
        s.set(ObdKeys.SHOWN.get(2), "");
        s.set(ObdKeys.SHOWN.get(3), "from_the_future");
        assertEquals(Arrays.asList(Metric.COOLANT, Metric.LOAD), ObdKeys.shown(s));
    }

    @Test
    public void historyKeepsTheNewest() {
        History h = new History();
        for (int i = 0; i < History.SIZE + 50; i++) h.add(i, i);
        h.add(5000, Double.NaN);
        long[] t = new long[History.SIZE];
        float[] v = new float[History.SIZE];
        assertEquals(History.SIZE, h.copy(0, t, v));
        assertEquals(50, t[0]);
        assertEquals(History.SIZE + 49, v[History.SIZE - 1], 0);
        assertEquals(10, h.copy(History.SIZE + 40, t, v));
        h.clear();
        assertEquals(0, h.copy(0, t, v));
    }

    @Test
    public void graphScale() {
        GraphScale g = new GraphScale();
        assertFalse(g.fit(new float[4], 0, 10));
        assertTrue(g.fit(new float[]{5, 5}, 2, 20));
        assertEquals(0, g.low, 0);
        assertEquals(20, g.high, 0.001);
        assertEquals(0.25, g.place(5), 0.001);
        assertTrue(g.fit(new float[]{-10, 90}, 2, 20));
        assertTrue(g.low < -10 && g.high > 90);
    }

    @Test
    public void boardForgetsOldValues() {
        LinkBoard b = new LinkBoard();
        assertTrue(Double.isNaN(b.value(Metric.SPEED, 0)));
        b.phase(Phase.CONNECTED);
        b.value(Metric.SPEED, 50, 1000);
        b.value(Metric.BATTERY, 12.5, 1000);
        assertEquals(50, b.value(Metric.SPEED, 2000), 0);
        assertTrue(Double.isNaN(b.value(Metric.SPEED, 1000 + 15_001)));
        b.phase(Phase.WAITING_CAR);
        assertTrue(Double.isNaN(b.value(Metric.SPEED, 1000)));
        assertEquals(12.5, b.value(Metric.BATTERY, 1000), 0);
        b.phase(Phase.RETRY);
        assertTrue(Double.isNaN(b.value(Metric.BATTERY, 1000)));
    }

    @Test
    public void deviceNamesAreCleaned() {
        assertEquals("OBDII (44:55)", PairedDevices.label("OBD\u0007II\u202E", "00:11:22:33:44:55"));
        assertEquals("00:11:22:33:44:55", PairedDevices.label(null, "00:11:22:33:44:55"));
    }

    @Test
    public void theHybridValueIsOfferedOnlyForACarThatHasIt() {
        Settings settings = new Settings(new MemoryStore());
        assertFalse(ObdKeys.choices(settings).contains(Metric.HYBRID_BATTERY));
        assertEquals(Metric.values().length - 1, ObdKeys.choices(settings).size());
        settings.set(ObdKeys.HYBRID, true);
        assertEquals(Arrays.asList(Metric.values()), ObdKeys.choices(settings));
        settings.set(ObdKeys.HYBRID, false);
        settings.set(ObdKeys.SHOWN.get(0), Metric.HYBRID_BATTERY.id);
        assertTrue(ObdKeys.choices(settings).contains(Metric.HYBRID_BATTERY));
    }
}
