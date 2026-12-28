/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.core.Cancel;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class LoadQueueTest {
    private final List<Integer> started = new ArrayList<>();
    private final List<Integer> cancelled = new ArrayList<>();
    private final Map<Integer, Consumer<Boolean>> open = new HashMap<>();
    private final List<Runnable> timers = new ArrayList<>();
    private final LoadQueue queue = new LoadQueue(2, (delay, r) -> {
        timers.add(r);
        return Cancel.NONE;
    });

    private Cancel add(int id) {
        return queue.add(answer -> {
            started.add(id);
            open.put(id, answer);
            return () -> cancelled.add(id);
        });
    }

    @Test
    public void nothingIsLostHoweverManyThereAre() {
        for (int i = 0; i < 200; i++) add(i);
        assertEquals(Arrays.asList(0, 1), started);
        for (int i = 0; i < 200; i++) open.get(i).accept(true);
        assertEquals(200, started.size());
    }

    @Test
    public void refusedWorkComesAgainFirst() {
        add(0);
        add(1);
        add(2);
        open.get(0).accept(false);
        assertEquals("waits a moment", Arrays.asList(0, 1), started);
        assertEquals(1, timers.size());
        timers.get(0).run();
        assertEquals(Arrays.asList(0, 1, 0), started);
        open.get(0).accept(true);
        assertEquals(Arrays.asList(0, 1, 0, 2), started);
    }

    @Test
    public void cancellingGivesThePlaceToTheNext() {
        Cancel first = add(0);
        add(1);
        Cancel waiting = add(2);
        add(3);
        waiting.cancel();
        first.cancel();
        first.cancel();
        assertEquals(Arrays.asList(0, 1, 3), started);
        assertEquals(Arrays.asList(0), cancelled);
        Cancel late = add(4);
        open.get(1).accept(true);
        open.get(4).accept(true);
        late.cancel();
        assertTrue("already ended", !cancelled.contains(4));
    }
}
