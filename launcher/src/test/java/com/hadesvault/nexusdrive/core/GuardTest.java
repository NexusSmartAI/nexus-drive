/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class GuardTest {
    private final List<Throwable> faults = new ArrayList<>();
    private final Guard guard = faults::add;

    @Test
    public void faultsOfWorkGoToTheOwner() {
        RuntimeException fault = new IllegalStateException();
        OutOfMemoryError memory = new OutOfMemoryError("test");
        guard.guard(() -> {
            throw fault;
        }).run();
        guard.guard(() -> {
            throw memory;
        }).run();
        assertSame(fault, faults.get(0));
        assertSame(memory, faults.get(1));
        List<String> ran = new ArrayList<>();
        guard.guard(() -> ran.add("x")).run();
        assertEquals(1, ran.size());
        assertEquals(2, faults.size());
    }

    @Test
    public void faultsOfAPositionListenerToo() {
        PositionSource.Listener l = guard.guard(new PositionSource.Listener() {
            @Override
            public void onFix(Fix fix) {
                throw new IllegalStateException();
            }

            @Override
            public void onState(PositionSource.State state) {
                throw new IllegalArgumentException();
            }
        });
        l.onFix(null);
        l.onState(PositionSource.State.FIXED);
        assertTrue(faults.get(0) instanceof IllegalStateException);
        assertTrue(faults.get(1) instanceof IllegalArgumentException);
    }
}
