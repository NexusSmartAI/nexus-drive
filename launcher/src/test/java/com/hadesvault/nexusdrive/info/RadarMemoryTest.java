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

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class RadarMemoryTest {
    private final RadarMemory memory = new RadarMemory();

    /** An owner who does not want Radar comes home a hundred times: its process is not started for that. */
    @Test
    public void whatOnlyTheOwnerCanChangeIsNotAskedAgain() {
        for (RadarSign wait : new RadarSign[]{RadarSign.NOT_SET_UP, RadarSign.NOTICE, RadarSign.FILES}) {
            assertTrue(memory.mustAsk(false));
            memory.files(false);
            assertNull(memory.known());
            memory.heard(RadarSign.CONNECTING);
            memory.heard(wait);
            for (int i = 0; i < 100; i++) {
                memory.shown();
                assertFalse(memory.mustAsk(false));
                assertEquals(wait, memory.known());
            }
            assertTrue("files may be read now", memory.mustAsk(true));
            memory.opensPages();
            assertTrue(memory.mustAsk(false));
            assertEquals("no blinking while it asks", wait, memory.known());
            memory.heard(RadarSign.LIVE);
        }
        memory.heard(RadarSign.STOPPED);
        assertTrue("it may have been started from elsewhere", memory.mustAsk(false));
        assertEquals(RadarSign.STOPPED, memory.known());
        memory.heard(RadarSign.LIVE);
        assertNull(memory.known());
    }

    @Test
    public void allowingTheFilesOnTheCardAlsoStartsRadar() {
        assertFalse(memory.filesCame(true));
        memory.files(false);
        memory.heard(RadarSign.FILES);
        assertFalse(memory.filesCame(false));
        assertTrue(memory.filesCame(true));
        memory.heard(RadarSign.LIVE);
        assertFalse(memory.filesCame(true));
    }

    @Test
    public void aStoppedRadarThatAndroidEndsIsNoFault() {
        memory.heard(RadarSign.STOPPED);
        assertTrue(memory.endsQuietly(RadarSign.ENDED));
        assertFalse(memory.endsQuietly(RadarSign.CLOSED));
        memory.starts();
        assertFalse("after a tap on Start the user must hear of it", memory.endsQuietly(RadarSign.ENDED));
        memory.heard(RadarSign.LIVE);
        assertFalse(memory.endsQuietly(RadarSign.ENDED));
    }

    @Test
    public void theRestIsNotStartedAgainByALostConnection() {
        memory.shown();
        memory.heard(RadarSign.STOPPED);
        assertEquals(120, memory.rest(1000, 120));
        memory.heard(RadarSign.ENDED);
        memory.heard(RadarSign.CONNECTING);
        memory.heard(RadarSign.CLOSED);
        memory.heard(RadarSign.STOPPED);
        assertEquals(30, memory.rest(1090, 120));
        assertEquals(0, memory.rest(5000, 120));
        memory.heard(RadarSign.LIVE);
        memory.heard(RadarSign.STOPPED);
        assertEquals("Radar has run since", 120, memory.rest(6000, 120));
        memory.shown();
        assertEquals(120, memory.rest(7000, 120));
    }

    @Test
    public void theRadarCardHearsOfTheCameraOfTheOtherCard() {
        List<String> heard = new ArrayList<>();
        OwnCamera.use("8");
        Cancel first = OwnCamera.listen(heard::add);
        OwnCamera.use("8");
        OwnCamera.use(null);
        OwnCamera.use("9");
        assertEquals(Arrays.asList("8", null, "9"), heard);
        List<String> next = new ArrayList<>();
        Cancel second = OwnCamera.listen(next::add);
        first.cancel(); // The old card goes after the new one has come.
        OwnCamera.use(null);
        second.cancel();
        OwnCamera.use("10");
        OwnCamera.use(null);
        assertEquals(3, heard.size());
        assertEquals(Arrays.asList("9", null), next);
    }
}
