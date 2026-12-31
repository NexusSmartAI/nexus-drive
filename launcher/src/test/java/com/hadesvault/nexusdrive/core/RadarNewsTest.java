/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.radar.client.RadarContract;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The two sources of the line on the home screen. */
public class RadarNewsTest {
    private final RadarNews news = new RadarNews();
    private final int[] calls = {0};
    private Cancel listener;

    @Before
    public void listen() {
        listener = news.listen(() -> calls[0]++);
    }

    private void left() {
        news.warning(RadarNews.Side.LEFT, RadarContract.LEVEL_WARNING, "Careful: Vehicle, left");
    }

    private void nothing() {
        assertEquals(RadarNews.Side.UNKNOWN, news.side());
        assertEquals(RadarContract.LEVEL_NONE, news.level());
        assertEquals("", news.text());
    }

    @Test
    public void nothingIsKnownAtFirst() {
        nothing();
        assertFalse(news.watching());
        assertNull(news.sound());
    }

    @Test
    public void aRepeatedWarningIsNoChange() {
        left();
        left();
        assertEquals(1, calls[0]);
        assertEquals(RadarNews.Side.LEFT, news.side());
        news.warning(RadarNews.Side.LEFT, RadarContract.LEVEL_DANGER, "Danger: Vehicle, left");
        assertEquals(2, calls[0]);
        news.warning(RadarNews.Side.LEFT, RadarContract.LEVEL_NONE, "old");
        nothing();
        assertEquals(3, calls[0]);
        listener.cancel();
        left();
        assertEquals(3, calls[0]);
    }

    @Test
    public void aRadarThatDoesNotWatchHasNoWarning() {
        news.watching(true);
        left();
        assertEquals(2, calls[0]);
        news.watching(false);
        nothing();
        assertEquals("one change, not two", 3, calls[0]);
        // Whoever fills it may hear of the warning before it hears that Radar runs.
        left();
        assertEquals(RadarContract.LEVEL_WARNING, news.level());
        news.watching(false);
        nothing();
    }

    @Test
    public void theWatchedSidesEndWithRadar() {
        assertTrue(news.views().unknown());
        news.watching(true);
        news.views(Views.of(3, 2, 1, 4));
        news.views(Views.of(3, 2, 1, 4));
        assertEquals("a repetition is no change", 2, calls[0]);
        assertEquals(Views.View.YES, news.views().at(RadarNews.Side.FRONT));
        assertEquals(Views.View.PARTLY, news.views().at(RadarNews.Side.REAR));
        assertEquals(Views.View.STARTING, news.views().at(RadarNews.Side.LEFT));
        assertEquals(Views.View.NOT, news.views().at(RadarNews.Side.RIGHT));
        left();
        news.watching(false);
        nothing();
        assertTrue(news.views().unknown());
        assertEquals("one change for all", 4, calls[0]);
        news.views(Views.of(3, 3, 3, 3));
        news.watching(false);
        assertTrue("also when it never said that it runs", news.views().unknown());
    }

    @Test
    public void aNumberOfALaterVersionIsNotKnown() {
        assertTrue(Views.of(5, -1, 99, 0).unknown());
        assertEquals("the numbers of the interface", Views.View.UNKNOWN.ordinal(), RadarContract.WATCH_UNKNOWN);
        assertEquals(Views.View.STARTING.ordinal(), RadarContract.WATCH_STARTING);
        assertEquals(Views.View.PARTLY.ordinal(), RadarContract.WATCH_PARTLY);
        assertEquals(Views.View.YES.ordinal(), RadarContract.WATCH_YES);
        assertEquals(Views.View.NOT.ordinal(), RadarContract.WATCH_NOT);
    }

    @Test
    public void onlyRadarChangesTheSound() {
        news.askSound(false);
        List<Boolean> asked = new ArrayList<>();
        news.onAskSound(asked::add);
        news.askSound(false);
        assertEquals(1, asked.size());
        assertFalse(asked.get(0));
        assertNull("not before Radar answers", news.sound());
        news.soundIs(false);
        news.soundIs(false);
        assertEquals(Boolean.FALSE, news.sound());
        assertEquals(1, calls[0]);
        news.soundIs(null);
        assertNull(news.sound());
        news.onAskSound(null);
        news.askSound(true);
        assertEquals(1, asked.size());
    }
}
