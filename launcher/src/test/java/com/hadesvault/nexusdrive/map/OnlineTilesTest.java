/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Https;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class OnlineTilesTest {
    private static final long SETTLE = OnlineTiles.SETTLE_MS;

    private final Env env = new Env();
    private final OnlineTiles tiles = new OnlineTiles(env, 100);

    private static final class Env implements OnlineTiles.Env {
        long now = 1000;
        boolean on = true;
        int lines = 2;
        final Set<Long> memory = new HashSet<>();
        final Map<Long, OnlineTiles.Disk> disk = new LinkedHashMap<>();
        final List<Long> reads = new ArrayList<>();
        final Map<Long, Consumer<OnlineTiles.Net>> open = new LinkedHashMap<>();
        final List<Long> asked = new ArrayList<>();
        private Runnable timer;
        private long timerAt;

        @Override
        public boolean on() {
            return on;
        }

        @Override
        public int lines() {
            return lines;
        }

        @Override
        public long elapsed() {
            return now;
        }

        @Override
        public Cancel later(long delayMs, Runnable r) {
            timer = r;
            timerAt = now + delayMs;
            return () -> timer = null;
        }

        @Override
        public boolean ready(long key) {
            return memory.contains(key);
        }

        @Override
        public void read(long key, Consumer<OnlineTiles.Disk> done) {
            reads.add(key);
            OnlineTiles.Disk found = disk.getOrDefault(key, OnlineTiles.Disk.NONE);
            if (found != OnlineTiles.Disk.NONE) memory.add(key);
            done.accept(found);
        }

        @Override
        public void load(long key, Consumer<OnlineTiles.Net> done) {
            asked.add(key);
            open.put(key, done);
        }

        void answer(OnlineTiles.Net result) {
            long key = open.keySet().iterator().next();
            if (result == OnlineTiles.Net.OK) memory.add(key);
            open.remove(key).accept(result);
        }

        void pass(long ms) {
            long end = now + ms;
            while (timer != null && timerAt <= end) {
                Runnable r = timer;
                timer = null;
                now = Math.max(now, timerAt);
                r.run();
            }
            now = end;
        }
    }

    private void want(long... keys) {
        tiles.want(keys, keys.length);
    }

    @Test
    public void onlyWantedPiecesAndNeverMoreThanTwoAtATime() {
        want(1, 2, 3, 4);
        assertTrue("first a short rest", env.asked.isEmpty());
        env.pass(SETTLE);
        assertEquals(2, env.open.size());
        env.answer(OnlineTiles.Net.OK);
        assertEquals(2, env.open.size());
        env.answer(OnlineTiles.Net.OK);
        env.answer(OnlineTiles.Net.OK);
        env.answer(OnlineTiles.Net.OK);
        assertEquals(java.util.Arrays.asList(1L, 2L, 3L, 4L), env.asked);
        env.pass(3_600_000);
        assertEquals("nothing in advance and nothing twice", 4, env.asked.size());
    }

    @Test
    public void aMapDownloadLeavesOneLine() {
        env.lines = 1;
        want(1, 2, 3);
        env.pass(SETTLE);
        assertEquals(1, env.open.size());
    }

    @Test
    public void whatIsLeftBehindIsNotAskedFor() {
        want(1, 2, 3, 4, 5);
        env.pass(SETTLE);
        want(8);
        env.answer(OnlineTiles.Net.OK);
        env.answer(OnlineTiles.Net.OK);
        env.pass(SETTLE);
        assertEquals(java.util.Arrays.asList(1L, 2L, 8L), env.asked);
    }

    @Test
    public void aFreshPieceOnTheDiskNeedsNoServerAndAnOldOneIsRenewed() {
        env.disk.put(1L, OnlineTiles.Disk.FRESH);
        env.disk.put(2L, OnlineTiles.Disk.OLD);
        want(1, 2);
        assertTrue("both are shown at once", env.memory.contains(1L) && env.memory.contains(2L));
        env.pass(SETTLE);
        assertEquals(java.util.Collections.singletonList(2L), env.asked);
    }

    @Test
    public void whatTheMemoryHasDroppedComesFromTheDiskAgain() {
        env.disk.put(1L, OnlineTiles.Disk.FRESH);
        want(1);
        want();
        env.memory.clear();
        want(1);
        assertEquals(2, env.reads.size());
        assertTrue(env.asked.isEmpty());
    }

    @Test
    public void withoutInternetThePausesGrow() {
        want(1);
        env.pass(SETTLE);
        long[] pauses = {5000, 15000, 30000, 60000, 120000, 300000, 300000};
        for (int i = 0; i < pauses.length; i++) {
            env.answer(OnlineTiles.Net.NO_LINE);
            env.pass(pauses[i] - 1);
            assertEquals(i + 1, env.asked.size());
            env.pass(1);
            assertEquals(i + 2, env.asked.size());
        }
    }

    @Test
    public void aNewNetworkEndsThePauseAtOnce() {
        want(1);
        env.pass(SETTLE);
        for (int i = 0; i < 6; i++) {
            env.answer(OnlineTiles.Net.NO_LINE);
            env.pass(300000);
        }
        env.answer(OnlineTiles.Net.NO_LINE);
        int before = env.asked.size();
        tiles.networkCame();
        assertEquals(before + 1, env.asked.size());
    }

    @Test
    public void aServerThatRefusesIsLeftAloneEvenWithANewNetwork() {
        want(1, 2);
        env.pass(SETTLE);
        env.answer(OnlineTiles.Net.REFUSED);
        env.answer(OnlineTiles.Net.REFUSED);
        tiles.networkCame();
        env.pass(OnlineTiles.REFUSED_MS - 1);
        assertEquals(2, env.asked.size());
        env.pass(1);
        assertEquals(4, env.asked.size());
        env.answer(OnlineTiles.Net.REFUSED);
        env.answer(OnlineTiles.Net.REFUSED);
        env.pass(2 * OnlineTiles.REFUSED_MS - 1);
        assertEquals("twice as long", 4, env.asked.size());
    }

    @Test
    public void aMissingPieceDoesNotStopTheOthers() {
        want(1, 2, 3);
        env.pass(SETTLE);
        env.answer(OnlineTiles.Net.MISSING);
        assertEquals(java.util.Arrays.asList(1L, 2L, 3L), env.asked);
        env.answer(OnlineTiles.Net.OK);
        env.answer(OnlineTiles.Net.OK);
        want(1);
        env.pass(OnlineTiles.MISSING_MS / 2);
        assertEquals(3, env.asked.size());
    }

    @Test
    public void switchedOffShowsTheDiskAndAsksNobody() {
        env.on = false;
        env.disk.put(1L, OnlineTiles.Disk.OLD);
        want(1, 2);
        env.pass(3_600_000);
        assertTrue(env.memory.contains(1L));
        assertTrue(env.asked.isEmpty());
        env.on = true;
        tiles.again();
        env.pass(SETTLE);
        assertEquals(2, env.asked.size());
    }

    @Test
    public void hiddenMapsAskForNothing() {
        want(1, 2, 3, 4);
        env.pass(SETTLE);
        tiles.stop();
        env.answer(OnlineTiles.Net.OK);
        env.answer(OnlineTiles.Net.NO_LINE);
        env.pass(3_600_000);
        tiles.networkCame();
        assertEquals(2, env.asked.size());
    }

    @Test
    public void whatTheServerSays() {
        assertEquals(OnlineTiles.Net.MISSING, OnlineMap.result(new Https.Refused(404)));
        for (int code : new int[]{403, 418, 429, 500, 503}) {
            assertEquals(OnlineTiles.Net.REFUSED, OnlineMap.result(new Https.Refused(code)));
        }
        assertEquals(OnlineTiles.Net.NO_LINE, OnlineMap.result(new IOException("no route")));
    }

    @Test
    public void addressAndKeys() {
        long day = TileKey.of(16, 47315, 31500, false);
        long night = TileKey.of(16, 47315, 31500, true);
        assertEquals("one picture for day and night", TileKey.online(day), TileKey.online(night));
        assertTrue(TileKey.isOnline(TileKey.online(night)));
        assertFalse(TileKey.isOnline(night));
        assertFalse(TileKey.night(TileKey.online(night)));
        assertEquals("https://tile.openstreetmap.org/16/47315/31500.png", OnlineMap.url(TileKey.online(night)));
        assertTrue(TileKey.isOnline(TileKey.parent(TileKey.online(day), 2)));
        assertEquals(14, TileKey.zoom(TileKey.parent(TileKey.online(day), 2)));
    }
}
