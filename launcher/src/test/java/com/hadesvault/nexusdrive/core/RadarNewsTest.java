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

    @Test
    public void theLightFollowsTheSpeed() {
        SpeedLight light = new SpeedLight();
        assertTrue(Float.isNaN(light.get()));
        int[] changes = {0};
        Cancel c = light.listen(() -> changes[0]++);
        light.set(Float.NaN);
        assertEquals(0, changes[0]);
        light.set(10);
        light.set(10);
        assertEquals(1, changes[0]);
        assertEquals(10, light.get(), 0);
        light.set(Float.NaN);
        assertEquals(2, changes[0]);
        c.cancel();
        light.set(5);
        assertEquals(2, changes[0]);
    }
}
