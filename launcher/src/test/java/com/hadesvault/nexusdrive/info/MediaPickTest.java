/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.media.session.PlaybackState;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class MediaPickTest {
    private static final int PLAY = PlaybackState.STATE_PLAYING;
    private static final int PAUSE = PlaybackState.STATE_PAUSED;

    @Test
    public void playingSessionWins() {
        assertEquals(-1, MediaPick.choose(Collections.emptyList(), -1));
        assertEquals(0, MediaPick.choose(Arrays.asList(PAUSE, PAUSE), -1));
        assertEquals(1, MediaPick.choose(Arrays.asList(PAUSE, PLAY), 0));
        assertEquals("no jumping between two that play", 1, MediaPick.choose(Arrays.asList(PLAY, PLAY), 1));
        assertEquals("a paused one stays", 1, MediaPick.choose(Arrays.asList(PAUSE, PAUSE), 1));
        assertEquals(0, MediaPick.choose(Arrays.asList(PAUSE), 5));
    }

    @Test
    public void states() {
        assertTrue(MediaPick.playing(PlaybackState.STATE_BUFFERING));
        assertFalse(MediaPick.playing(PlaybackState.STATE_NONE));
        assertFalse(MediaPick.playing(PlaybackState.STATE_ERROR));
    }

    @Test
    public void textsAreOneShortLine() {
        assertEquals("b c", MediaPick.text(null, " \n ", " b\n\tc\u0000 "));
        assertEquals("", MediaPick.text(null, ""));
        assertEquals(200, MediaPick.text("x".repeat(100000)).length());
    }

    @Test
    public void coverSizes() {
        assertArrayEquals(new int[]{160, 80}, MediaPick.coverSize(1000, 500, 160));
        assertArrayEquals(new int[]{50, 40}, MediaPick.coverSize(50, 40, 160));
        assertArrayEquals(new int[]{160, 1}, MediaPick.coverSize(9000, 1, 160));
        assertArrayEquals(new int[]{0, 0}, MediaPick.coverSize(0, 5, 160));
    }
}
