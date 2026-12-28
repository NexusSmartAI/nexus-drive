/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.PositionSource.State;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PositionHubTest {
    private final FakeClock clock = new FakeClock();
    private final Gps gps = new Gps();
    private final List<State> light = new ArrayList<>();
    private final List<Fix> fixes = new ArrayList<>();
    private final PositionHub hub = new PositionHub(gps, light::add, fixes::add);

    private final class Gps implements PositionHub.Receiver {
        boolean present = true;
        boolean permitted = true;
        boolean on = true;
        int starts;
        int stops;
        int faults;
        int idles;

        @Override
        public boolean present() {
            return present;
        }

        @Override
        public boolean permitted() {
            return permitted;
        }

        @Override
        public boolean switchedOn() {
            return on;
        }

        @Override
        public boolean start() {
            starts++;
            return true;
        }

        @Override
        public void stop() {
            stops++;
        }

        @Override
        public long now() {
            return clock.now;
        }

        @Override
        public Cancel later(long delayMs, Runnable r) {
            return clock.later(delayMs, r);
        }

        @Override
        public void fault(RuntimeException e) {
            faults++;
        }

        @Override
        public void idle() {
            idles++;
        }
    }

    private static final class Log implements PositionSource.Listener {
        final List<State> states = new ArrayList<>();
        int fixes;

        @Override
        public void onFix(Fix fix) {
            fixes++;
        }

        @Override
        public void onState(State state) {
            states.add(state);
        }
    }

    private void fix() {
        hub.raw(6.9, 79.86, 10, 90, 5, clock.now, 1_798_000_000_000L);
    }

    @Test
    public void runsOnlyWhileSomebodyListens() {
        assertEquals(0, gps.starts);
        Cancel a = hub.listen(new Log());
        Cancel b = hub.listen(new Log());
        assertEquals(1, gps.starts);
        a.cancel();
        a.cancel();
        assertEquals(0, gps.stops);
        assertEquals(0, gps.idles);
        fix();
        hub.permissionChanged();
        assertEquals("only a new start", 0, gps.idles);
        b.cancel();
        assertEquals("the status light goes off", 1, gps.idles);
        assertEquals(2, gps.stops);
        assertFalse(hub.running());
        assertEquals("no timer stays", 0, clock.waiting());
    }

    @Test
    public void staleFixEndsFixed() {
        Log log = new Log();
        hub.listen(log);
        fix();
        clock.pass(2900);
        assertEquals(State.FIXED, hub.state());
        clock.pass(200);
        assertEquals(Arrays.asList(State.SEARCHING, State.FIXED, State.SEARCHING), log.states);
        assertFalse(hub.last().isFresh(clock.now));
        assertEquals(State.SEARCHING, light.get(light.size() - 1));
    }

    @Test
    public void newListenerHearsTheStateOnce() {
        hub.listen(new Log());
        fix();
        Log late = new Log();
        hub.listen(late);
        assertEquals(Arrays.asList(State.FIXED), late.states);
    }

    @Test
    public void oldAndFutureTimes() {
        hub.listen(new Log());
        hub.raw(6.9, 79.86, 10, 90, 5, clock.now - 5000, 0);
        assertEquals(State.SEARCHING, hub.state());
        assertEquals(1, hub.rejected());
        hub.raw(6.9, 79.86, 10, 90, 5, clock.now + 9000, 1_798_000_000_000L);
        assertEquals(clock.now, hub.last().elapsedMs);
        assertEquals("the receiver's own time goes on", 1_798_000_000_000L, hub.last().utcMs);
    }

    @Test
    public void permissionGivenLater() {
        gps.permitted = false;
        Log log = new Log();
        hub.listen(log);
        assertEquals(0, gps.starts);
        gps.permitted = true;
        hub.permissionChanged();
        assertEquals(1, gps.starts);
        assertEquals(Arrays.asList(State.NO_PERMISSION, State.SEARCHING), log.states);
    }

    @Test
    public void whatIsMissingIsFoundLaterWithoutATap() {
        gps.permitted = false;
        Log log = new Log();
        Cancel c = hub.listen(log);
        clock.pass(300_000);
        assertEquals("said only once", Arrays.asList(State.NO_PERMISSION), log.states);
        assertEquals(1, clock.waiting());
        gps.permitted = true;
        clock.pass(60_000);
        assertEquals(1, gps.starts);
        assertEquals(Arrays.asList(State.NO_PERMISSION, State.SEARCHING), log.states);
        clock.pass(300_000);
        assertEquals("it looks no more", 1, gps.starts);
        c.cancel();
        assertEquals(0, clock.waiting());
    }

    @Test
    public void aPlayerWithoutGpsIsNotAFault() {
        gps.present = false;
        gps.permitted = false;
        gps.on = false;
        assertEquals(State.NO_RECEIVER, hub.state());
        Log log = new Log();
        for (int i = 0; i < 3; i++) hub.listen(log).cancel();
        hub.listen(log);
        hub.permissionChanged();
        assertEquals(State.NO_RECEIVER, hub.state());
        for (State s : log.states) assertEquals(State.NO_RECEIVER, s);
        assertEquals("never registered", 0, gps.starts);
        assertEquals(0, gps.stops);
        assertEquals(0, gps.faults);
        assertFalse(hub.running());
    }

    @Test
    public void switchedOffAndOn() {
        gps.on = false;
        Log log = new Log();
        hub.listen(log);
        assertEquals(State.SWITCHED_OFF, hub.state());
        gps.on = true;
        hub.switched(true);
        fix();
        hub.switched(false);
        assertEquals(Arrays.asList(State.SWITCHED_OFF, State.SEARCHING, State.FIXED, State.SWITCHED_OFF), log.states);
        clock.pass(5000);
        assertEquals("the stale timer has ended", State.SWITCHED_OFF, hub.state());
    }

    @Test
    public void aBrokenListenerIsDropped() {
        Log good = new Log();
        hub.listen(new PositionSource.Listener() {
            @Override
            public void onFix(Fix fix) {
                throw new IllegalStateException();
            }

            @Override
            public void onState(State state) {
            }
        });
        hub.listen(good);
        fix();
        clock.pass(1000);
        fix();
        assertEquals(2, good.fixes);
        assertEquals(1, gps.faults);
        assertEquals(1, hub.listeners());
    }

    @Test
    public void quickReturnKeepsAFreshFix() {
        hub.listen(new Log()).cancel();
        Cancel c = hub.listen(new Log());
        fix();
        c.cancel();
        clock.pass(1000);
        Log log = new Log();
        hub.listen(log);
        assertEquals(Arrays.asList(State.FIXED), log.states);
        clock.pass(2500);
        assertEquals(State.SEARCHING, hub.state());
        assertTrue(hub.running());
    }
}
