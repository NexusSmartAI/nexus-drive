/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Views;
import com.hadesvault.radar.client.RadarContract;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RadarWatchTest {
    private final List<String> done = new ArrayList<>();
    private final RadarNews news = new RadarNews();
    private long now;
    private long due;
    private Runnable job;
    private boolean binds = true;

    private final RadarWatch watch = new RadarWatch(new RadarWatch.Actions() {
        @Override
        public boolean bind() {
            done.add("bind");
            return binds;
        }

        @Override
        public void unbind() {
            done.add("unbind");
        }

        @Override
        public void sound(boolean on) {
            done.add(on ? "sound" : "mute");
        }
    }, (ms, r) -> {
        due = now + ms;
        job = r;
        Cancel c = () -> {
            if (job == r) job = null;
        };
        return c;
    }, news);

    private void pass(long ms) {
        now += ms;
        if (job == null || due > now) return;
        Runnable r = job;
        job = null;
        r.run();
    }

    private void connect() {
        watch.home(true);
        watch.runs(true);
        watch.onConnected();
    }

    @Test
    public void onlyBesideARunningRadarAndWhileHomeIsSeen() {
        watch.home(true);
        assertEquals("a stopped Radar is left alone", "[]", done.toString());
        watch.runs(true);
        watch.home(true);
        assertEquals("[bind]", done.toString());
        assertFalse("nothing was heard yet", news.watching());
        watch.onConnected();
        assertTrue(news.watching());
        watch.home(false);
        assertEquals("[bind, unbind]", done.toString());
        assertFalse(news.watching());
        watch.home(true);
        assertEquals("[bind, unbind, bind]", done.toString());
    }

    @Test
    public void aWarningHasItsSideAndEndsWhenRadarSaysSo() {
        connect();
        watch.onWarning(RadarContract.SIDE_LEFT, 2, "Careful");
        assertEquals(RadarNews.Side.LEFT, news.side());
        watch.onWarning(RadarContract.SIDE_FRONT, 3, "Danger");
        assertEquals(RadarNews.Side.FRONT, news.side());
        watch.onWarning(RadarContract.SIDE_REAR, 1, "Seen");
        assertEquals(RadarNews.Side.REAR, news.side());
        watch.onWarning(RadarContract.SIDE_RIGHT, 1, "Seen");
        assertEquals(RadarNews.Side.RIGHT, news.side());
        watch.onWarning(9, 2, "Careful");
        assertEquals("a side of a later version", RadarNews.Side.UNKNOWN, news.side());
        assertEquals(2, news.level());
        watch.onWarning(0, 0, "");
        assertEquals(0, news.level());
        assertNull("nothing waits any more", job);
    }

    @Test
    public void withoutARepetitionTheWarningEnds() {
        connect();
        watch.onWarning(3, 2, "Careful");
        for (int i = 0; i < 5; i++) {
            pass(1000);
            watch.onWarning(3, 2, "Careful");
        }
        assertEquals(2, news.level());
        pass(RadarWatch.SILENCE_MS - 1);
        assertEquals(2, news.level());
        pass(1);
        assertEquals(0, news.level());
        assertEquals("", news.text());
    }

    @Test
    public void itEndsWithTheProcessOfRadar() {
        connect();
        watch.onWarning(3, 3, "Danger");
        watch.onEnded();
        assertEquals(0, news.level());
        assertFalse(news.watching());
        watch.runs(false);
        assertEquals("no new connection, which would start the process", "[bind]", done.toString());
        watch.onWarning(3, 3, "too late");
        assertEquals(0, news.level());
        watch.runs(true);
        assertEquals("[bind, bind]", done.toString());
    }

    @Test
    public void itEndsWhenRadarIsStopped() {
        connect();
        watch.onWarning(3, 3, "Danger");
        watch.runs(false);
        assertEquals("[bind, unbind]", done.toString());
        assertEquals(0, news.level());
        assertNull(job);
    }

    @Test
    public void theSoundGoesToRadarAndComesBackFromIt() {
        news.askSound(false);
        assertEquals("nobody is there", "[]", done.toString());
        connect();
        watch.onSound(true);
        news.askSound(false);
        assertEquals("[bind, mute]", done.toString());
        assertEquals("only Radar says what is so", true, news.sound());
        watch.onSound(false);
        assertEquals(false, news.sound());
        watch.home(false);
        assertEquals("Radar keeps it", false, news.sound());
    }

    @Test
    public void theWatchedSidesHoldOnlyWhileRadarRepeatsThem() {
        connect();
        assertTrue("an older Radar says nothing", news.views().unknown());
        watch.onWatched(3, 3, 2, 4);
        for (int i = 0; i < 5; i++) {
            pass(1000);
            watch.onWatched(3, 3, 2, 4);
        }
        assertEquals(Views.of(3, 3, 2, 4), news.views());
        pass(RadarWatch.SILENCE_MS - 1);
        assertEquals(Views.of(3, 3, 2, 4), news.views());
        pass(1);
        assertTrue("Radar hangs", news.views().unknown());
        watch.onWatched(3, 3, 3, 3);
        watch.onWatched(0, 0, 0, 0);
        assertTrue("Radar is stopped", news.views().unknown());
        assertNull("nothing waits any more", job);
    }

    @Test
    public void theWatchedSidesEndWithTheConnection() {
        watch.home(true);
        watch.runs(true);
        watch.onWatched(3, 3, 3, 3);
        assertTrue("before the connection", news.views().unknown());
        watch.onConnected();
        watch.onWatched(3, 3, 3, 3);
        assertFalse(news.views().unknown());
        watch.onEnded();
        assertTrue("its process died", news.views().unknown());
        assertNull(job);
        watch.onWatched(3, 3, 3, 3);
        assertTrue("too late", news.views().unknown());
        watch.runs(true);
        watch.onConnected();
        assertTrue("nothing old comes back", news.views().unknown());
        watch.onWatched(3, 3, 3, 3);
        watch.home(false);
        assertTrue(news.views().unknown());
        watch.home(true);
        watch.onConnected();
        watch.onWatched(3, 3, 3, 3);
        watch.runs(false);
        assertTrue("Radar is stopped", news.views().unknown());
    }

    /** From home to the settings and back. */
    @Test
    public void thePageWithTheSwitchHasAConnectionAlsoBesideAStoppedRadar() {
        watch.page(true);
        assertEquals("[bind]", done.toString());
        watch.onConnected();
        watch.onSound(true);
        assertEquals(true, news.sound());
        assertFalse("Radar does not run", news.watching());
        watch.onWarning(3, 2, "Careful");
        assertEquals(0, news.level());
        watch.runs(true);
        assertTrue(news.watching());
        watch.home(true);
        watch.page(false);
        assertEquals("the same connection goes on", "[bind]", done.toString());
        watch.home(false);
        assertEquals("[bind, unbind]", done.toString());
    }

    /** Android may end the process of a stopped Radar while the settings are open. */
    @Test
    public void aTapOnTheSoundBringsAnEndedConnectionBack() {
        watch.page(true);
        watch.onConnected();
        watch.onSound(true);
        watch.onEnded();
        assertEquals("not by itself", "[bind]", done.toString());
        assertTrue(news.askSound(true));
        assertTrue(news.askSound(false));
        assertEquals("[bind, bind]", done.toString());
        watch.onConnected();
        assertEquals("only the last wish", "[bind, bind, mute]", done.toString());
        watch.onEnded();
        news.askSound(true);
        watch.page(false);
        watch.page(true);
        watch.onConnected();
        assertFalse("nobody waits for it any more", done.contains("sound"));
        watch.onEnded();
        binds = false;
        assertFalse("the page has to say it", news.askSound(true));
    }
}
