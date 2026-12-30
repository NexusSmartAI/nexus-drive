/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RadarKeeperTest {
    private final List<String> done = new ArrayList<>();
    private boolean allowed = true;
    private boolean ours = true;
    private long now = 50_000;
    private long due = -1;
    private Runnable job;

    private final RadarKeeper keeper = new RadarKeeper(new RadarKeeper.Actions() {
        @Override
        public void bind() {
            done.add("bind");
        }

        @Override
        public void unbind() {
            done.add("unbind");
        }

        @Override
        public boolean ours() {
            return ours;
        }

        @Override
        public void ask() {
            done.add("ask");
        }

        @Override
        public boolean again() {
            done.add("again");
            return allowed;
        }
    }, (ms, r) -> {
        due = now + ms;
        job = r;
        Cancel c = () -> {
            if (job == r) job = null;
        };
        return c;
    }, () -> now);

    private void pass(long ms) {
        long end = now + ms;
        while (job != null && due <= end) {
            now = due;
            Runnable r = job;
            job = null;
            r.run();
        }
        now = end;
    }

    private int count(String what) {
        int n = 0;
        for (String s : done) if (s.equals(what)) n++;
        return n;
    }

    @Test
    public void besideTheSeparateAppNothingIsStarted() {
        ours = false;
        keeper.begin();
        pass(600_000);
        assertEquals("only listens, which starts nothing", "[bind]", done.toString());
        ours = true;
        keeper.onRuns();
        ours = false;
        keeper.onEnded();
        pass(600_000);
        assertEquals("it was installed meanwhile", "[bind]", done.toString());
    }

    /** So it was once: home was made anew, and another app covered it before the card had heard from Radar. */
    @Test
    public void aNewHomeProcessAsksOnceWhateverIsInFront() {
        keeper.begin();
        pass(3000);
        assertEquals("[bind, ask]", done.toString());
        pass(3_600_000);
        assertEquals("nothing is asked again and again", 1, count("ask"));
    }

    @Test
    public void aRadarThatRunsIsNotAsked() {
        keeper.begin();
        pass(100);
        keeper.onRuns();
        pass(60_000);
        assertEquals("[bind]", done.toString());
    }

    @Test
    public void itComesBackWithinSeconds() {
        keeper.begin();
        keeper.onRuns();
        pass(100_000);
        keeper.onEnded();
        pass(5000);
        assertEquals(1, count("again"));
        keeper.onRuns();
        pass(600_000);
        assertEquals(1, count("again"));
    }

    /** Mostly Android is quicker. */
    @Test
    public void whenAndroidHasStartedItAlreadyNothingIsDone() {
        keeper.begin();
        keeper.onRuns();
        keeper.onEnded();
        pass(1000);
        keeper.onRuns();
        pass(600_000);
        assertEquals("[bind]", done.toString());
    }

    @Test
    public void itGivesUpAfterRepeatedEnds() {
        keeper.begin();
        for (int i = 0; i < 50; i++) {
            keeper.onRuns();
            pass(2000);
            keeper.onEnded();
            pass(90_000);
        }
        assertTrue(done.toString(), count("again") <= RadarKeeper.PAUSES_MS.length);
        assertEquals("nothing waits any more", null, job);
    }

    @Test
    public void aRadarThatDoesNotAnswerIsNotTriedForEver() {
        keeper.begin();
        keeper.onRuns();
        keeper.onEnded();
        pass(3_600_000);
        assertEquals(RadarKeeper.PAUSES_MS.length, count("again"));
    }

    @Test
    public void aLongGoodRunForgetsTheOldEnds() {
        keeper.begin();
        for (int i = 0; i < 10; i++) {
            keeper.onRuns();
            pass(RadarKeeper.STEADY_MS);
            keeper.onEnded();
            pass(4000);
        }
        assertEquals(10, count("again"));
    }

    /** Android tells the end first and then that the connection is dead. */
    @Test
    public void aStopByTheOwnerStaysAStop() {
        keeper.begin();
        keeper.onRuns();
        pass(5000);
        keeper.onEnded();
        keeper.onStopped();
        pass(3_600_000);
        assertEquals("only listens again", "[bind, unbind, bind]", done.toString());
    }

    @Test
    public void whereAndroidForbidsItRadarCanStillShowItsNotification() {
        allowed = false;
        keeper.begin();
        keeper.onRuns();
        keeper.onEnded();
        pass(3_600_000);
        assertEquals("[bind, again, ask]", done.toString());
    }
}
