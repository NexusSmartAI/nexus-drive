/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import static org.junit.Assert.assertEquals;

import com.hadesvault.nexusdrive.core.Reversing.State;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class ReversingTest {
    /** The values that were seen on such a player. */
    @Test
    public void knownValues() {
        assertEquals(State.NO, Reversing.state("0", "none", "none"));
        assertEquals(State.NO, Reversing.state("0", "stop", "none"));
        assertEquals(State.YES, Reversing.state("1", "start", "hdavm"));
        assertEquals("nothing can be read", State.UNKNOWN, Reversing.state("", null, " "));
    }

    @Test
    public void oneSignIsEnoughAndUnknownWordsCountAsReversing() {
        assertEquals(State.YES, Reversing.state("1", "none", "none"));
        assertEquals(State.YES, Reversing.state("0", "start", "none"));
        assertEquals(State.YES, Reversing.state("0", "stop", "hdavm"));
        assertEquals(State.YES, Reversing.state("2", "", ""));
        assertEquals(State.YES, Reversing.state("0", "prepare", ""));
        assertEquals(State.NO, Reversing.state("0", "", ""));
    }

    @Test
    public void readsTheThreeProperties() {
        Map<String, String> live = new HashMap<>();
        assertEquals(State.UNKNOWN, Reversing.now(k -> live.getOrDefault(k, "")));
        live.put("sys.xy.backcar.status", "0");
        live.put("runtime.backcar.status", "stop");
        live.put("runtime.backcar.type", "none");
        assertEquals(State.NO, Reversing.now(k -> live.getOrDefault(k, "")));
        live.put("runtime.backcar.status", "start");
        assertEquals(State.YES, Reversing.now(k -> live.getOrDefault(k, "")));
        assertEquals(State.UNKNOWN, Reversing.now(k -> {
            throw new IllegalStateException();
        }));
        assertEquals("not on this computer", State.UNKNOWN, Reversing.now());
    }
}
