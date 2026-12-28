/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;

import org.junit.Test;

import java.io.IOException;
import java.util.function.Consumer;

public class WeatherFeedTest {
    private static final long MINUTE = 60000;
    private final FakeClock clock = new FakeClock();
    private final Env env = new Env();
    private final WeatherFeed feed = new WeatherFeed(env);
    private int changes;

    private final class Env implements WeatherFeed.Env, PositionSource {
        long wallShift = 1767248100000L;
        boolean online = true;
        WeatherStored cache;
        Fix last;
        Listener listener;
        State state = State.SEARCHING;
        int fetches;
        double lat;
        boolean cancelled;
        Consumer<WeatherStored> done;
        Runnable failed;

        @Override
        public long wallMs() {
            return clock.now + wallShift;
        }

        @Override
        public long elapsedMs() {
            return clock.now;
        }

        @Override
        public boolean online() {
            return online;
        }

        @Override
        public Cancel later(long delayMs, Runnable r) {
            return clock.later(delayMs, r);
        }

        @Override
        public PositionSource position() {
            return this;
        }

        @Override
        public Cancel load(Consumer<WeatherStored> done) {
            done.accept(cache);
            return Cancel.NONE;
        }

        @Override
        public Cancel fetch(double lat, double lon, Consumer<WeatherStored> done, Runnable failed) {
            fetches++;
            this.lat = lat;
            this.done = done;
            this.failed = failed;
            cancelled = false;
            return () -> cancelled = true;
        }

        void answer() {
            done.accept(stored(wallMs(), clock.now));
        }

        @Override
        public Cancel listen(Listener l) {
            listener = l;
            l.onState(state);
            return () -> listener = null;
        }

        @Override
        public Fix last() {
            return last;
        }

        @Override
        public State state() {
            return state;
        }

        @Override
        public void permissionChanged() {
        }
    }

    private static WeatherStored stored(long wall, long elapsed) {
        try {
            return new WeatherStored(wall, elapsed, 6.93, 79.86, WeatherSamples.body(24));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static Fix fix(double lat) {
        return new Fix(lat, 80, 0, Float.NaN, 5, 0);
    }

    private void start() {
        feed.start(() -> changes++);
    }

    @Test
    public void waitsForAPositionAndLetsGpsGo() {
        start();
        assertEquals(WeatherFeed.Need.POSITION, feed.need());
        assertEquals(0, env.fetches);
        env.listener.onFix(fix(7.1));
        assertNull("GPS is released", env.listener);
        assertEquals(1, env.fetches);
        assertNull(feed.moment());
        env.answer();
        assertNotNull(feed.moment());
        assertTrue(changes > 0);
    }

    @Test
    public void aNewNetworkEndsTheLongPause() {
        env.last = fix(7.1);
        start();
        for (int i = 0; i < 5; i++) {
            env.failed.run();
            int asked = env.fetches;
            while (env.fetches == asked) clock.pass(MINUTE);
        }
        env.failed.run();
        int before = env.fetches;
        clock.pass(MINUTE);
        assertEquals("in the long pause", before, env.fetches);
        feed.networkCame();
        assertEquals(before + 1, env.fetches);
        env.failed.run();
        feed.networkCame();
        assertEquals("not two in a moment", before + 1, env.fetches);
        clock.pass(WeatherFeed.GIVEN_UP_PAUSE_MS);
        assertEquals(before + 2, env.fetches);
        env.answer();
        clock.pass(MINUTE);
        feed.networkCame();
        assertEquals("a new report is not loaded again", before + 2, env.fetches);
    }

    /** A hotspot is first there unconfirmed, the request hangs, and then Android confirms the network. */
    @Test
    public void aNetworkThatComesDuringARequestIsNotForgotten() {
        env.last = fix(7.1);
        start();
        clock.pass(5000);
        feed.networkCame();
        assertEquals("one at a time", 1, env.fetches);
        clock.pass(4000);
        env.failed.run();
        assertEquals("no failure of the new network", 0, feed.failures());
        assertEquals(WeatherFeed.Need.LOADING, feed.need());
        clock.pass(WeatherFeed.GIVEN_UP_PAUSE_MS);
        assertEquals(2, env.fetches);
        env.failed.run();
        assertEquals("the next one counts again", 1, feed.failures());
        clock.pass(MINUTE);
        assertEquals(2, env.fetches);
    }

    @Test
    public void internetThatComesLaterIsUsedAtOnce() {
        env.last = fix(7.1);
        env.online = false;
        start();
        assertEquals(WeatherFeed.Need.NETWORK, feed.need());
        env.online = true;
        feed.networkCame();
        assertEquals(1, env.fetches);
        feed.stop();
        feed.networkCame();
        assertEquals("not while hidden", 1, env.fetches);
    }

    @Test
    public void atMostEvery30Minutes() {
        env.last = fix(7.1);
        start();
        env.answer();
        clock.pass(29 * MINUTE);
        feed.refresh();
        for (int i = 0; i < 5; i++) {
            feed.stop();
            start();
        }
        assertEquals(1, env.fetches);
        clock.pass(2 * MINUTE);
        assertEquals(2, env.fetches);
    }

    @Test
    public void freshCacheNeedsNoNetwork() {
        env.last = fix(7.1);
        env.cache = stored(env.wallMs() - 10 * MINUTE, -1);
        start();
        assertEquals(0, env.fetches);
        assertEquals(10, feed.moment().ageMinutes);
        clock.pass(21 * MINUTE);
        assertEquals(1, env.fetches);
    }

    @Test
    public void nothingRunsWhenHidden() {
        start();
        feed.stop();
        assertNull(env.listener);
        assertEquals(0, clock.waiting());
        env.last = fix(7.1);
        clock.pass(300 * MINUTE);
        assertEquals(0, env.fetches);
        start();
        assertEquals(1, env.fetches);
        feed.stop();
        assertTrue(env.cancelled);
        for (int i = 0; i < 5; i++) {
            start();
            feed.stop();
        }
        start();
        assertEquals("the old request may still hold its connection", 1, env.fetches);
        clock.pass(WeatherFeed.GIVEN_UP_PAUSE_MS - 1);
        assertEquals(1, env.fetches);
        clock.pass(1);
        assertEquals("our own stop is no failure", 2, env.fetches);
        assertEquals(0, feed.failures());
        env.answer();
        assertNotNull(feed.moment());
    }

    @Test
    public void aStopKeepsThePauseAfterFailures() {
        env.last = fix(7.1);
        start();
        env.failed.run();
        clock.pass(2 * MINUTE);
        assertEquals(2, env.fetches);
        feed.stop();
        start();
        clock.pass(MINUTE);
        assertEquals("one failure before: 2 minutes", 2, env.fetches);
        clock.pass(MINUTE);
        assertEquals(3, env.fetches);
        assertEquals(1, feed.failures());
    }

    @Test
    public void aFaultInTheFirstAnswerLeavesNoGpsBehind() {
        env.state = PositionSource.State.NO_PERMISSION;
        feed.start(feed::stop);
        assertNull(env.listener);
        assertEquals(0, clock.waiting());
    }

    @Test
    public void pausesGrowAfterFailures() {
        env.last = fix(7.1);
        start();
        env.failed.run();
        assertEquals(WeatherFeed.Need.SERVER, feed.need());
        clock.pass(MINUTE);
        assertEquals(1, env.fetches);
        clock.pass(MINUTE);
        assertEquals(2, env.fetches);
        env.failed.run();
        clock.pass(3 * MINUTE);
        assertEquals(2, env.fetches);
        feed.refresh();
        assertEquals("a tap may try at once", 3, env.fetches);
        assertEquals(0, WeatherFeed.pause(0));
        assertEquals(16 * MINUTE, WeatherFeed.pause(4));
        assertEquals(30 * MINUTE, WeatherFeed.pause(50));
    }

    @Test
    public void offlineIsNoFailure() {
        env.last = fix(7.1);
        env.online = false;
        start();
        assertEquals(WeatherFeed.Need.NETWORK, feed.need());
        env.online = true;
        clock.pass(MINUTE);
        assertEquals(1, env.fetches);
    }

    @Test
    public void usesTheOldPlaceWithoutGps() {
        env.cache = stored(env.wallMs() - 60 * MINUTE, -1);
        start();
        assertEquals(0, env.fetches);
        clock.pass(WeatherFeed.PLACE_WAIT_MS);
        assertEquals(1, env.fetches);
        assertEquals(6.93, env.lat, 0);
        assertNull(env.listener);
    }

    @Test
    public void saysWhatIsMissing() {
        env.state = PositionSource.State.NO_PERMISSION;
        start();
        assertEquals(WeatherFeed.Need.PERMISSION, feed.need());
        env.listener.onState(PositionSource.State.SWITCHED_OFF);
        assertEquals(WeatherFeed.Need.LOCATION_OFF, feed.need());
        env.listener.onState(PositionSource.State.NO_RECEIVER);
        assertEquals(WeatherFeed.Need.NO_GPS, feed.need());
    }

    @Test
    public void aClockJumpDoesNotHurtAReportOfThisRun() {
        env.last = fix(7.1);
        start();
        env.answer();
        env.wallShift -= 1000L * 24 * 60 * MINUTE;
        clock.pass(5 * MINUTE);
        assertEquals(5, feed.moment().ageMinutes);
        assertEquals(1, env.fetches);
    }
}
