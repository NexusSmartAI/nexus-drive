/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;

import com.hadesvault.nexusdrive.core.MemoryStore;
import com.hadesvault.nexusdrive.core.Settings;

import org.junit.Test;

public class PageMemoryTest {
    private final Settings settings = new Settings(new MemoryStore());

    @Test
    public void theFirstPageWithoutAChoice() {
        assertEquals("", PageMemory.now(settings, 5, 0));
        assertEquals("", PageMemory.now(settings, -1, 0));
    }

    @Test
    public void theChoiceStaysUntilTheNextStart() {
        PageMemory.chosen(settings, "map", 5, 1000);
        assertEquals("map", PageMemory.now(settings, 5, 1000));
        assertEquals("a short sleep", "map", PageMemory.now(settings, 5, 1000 + PageMemory.SLEEP_MS - 1));
        assertEquals("a new start", "", PageMemory.now(settings, 6, 0));
    }

    /** One page for each place; the longest pair must fit into the setting. */
    @Test
    public void bothPlacesAreKept() {
        PageMemory.chosen(settings, "radar camera", 5, 0);
        assertEquals("radar camera", PageMemory.now(settings, 5, 0));
    }

    @Test
    public void aLongSleepIsANewStart() {
        PageMemory.chosen(settings, "map", 5, 1000);
        assertEquals("", PageMemory.now(settings, 5, 1000 + PageMemory.SLEEP_MS));
    }

    @Test
    public void withoutANumberOfTheStartRadarComesFirst() {
        PageMemory.chosen(settings, "map", -1, 0);
        assertEquals("", PageMemory.now(settings, -1, 0));
    }
}
