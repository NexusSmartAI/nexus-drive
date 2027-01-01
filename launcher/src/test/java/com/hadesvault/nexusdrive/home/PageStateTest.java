/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PageStateTest {
    private static final List<String> BOTH = Arrays.asList("camera", "phone");
    private static final List<String> NONE = Collections.emptyList();
    private static final float LEAST = 40;

    private final PageState s = new PageState();

    @Before
    public void twoPages() {
        s.set(BOTH);
    }

    @Test
    public void theFirstPageIsSeenFirst() {
        assertEquals("camera", s.id());
        assertEquals(1, s.next());
        assertTrue(s.rests(0));
        assertFalse(s.rests(1));
        assertFalse("a card that is no page here", s.rests(-1));
    }

    /** Only a page that has arrived counts as seen, so that its widget starts after the slide. */
    @Test
    public void noPageRestsDuringASlide() {
        assertTrue(s.turn(1));
        assertEquals("phone", s.id());
        assertFalse(s.rests(0) || s.rests(1));
        s.arrived();
        assertTrue(s.rests(1));
        assertFalse(s.rests(0));
    }

    @Test
    public void twoQuickTurnsLeadBack() {
        assertTrue(s.turn(s.next()));
        assertTrue(s.turn(s.next()));
        assertEquals("camera", s.id());
        assertFalse(s.rests(0));
        s.arrived();
        assertTrue(s.rests(0));
    }

    @Test
    public void nothingMovesToThePresentPageOrToNone() {
        assertFalse(s.turn(0));
        assertFalse(s.turn(2));
        assertFalse(s.turn(-1));
        assertTrue(s.rests(0));
    }

    /** The words hold the pages of both places. */
    @Test
    public void readsItsPageFromTheWords() {
        assertTrue(s.page("map phone"));
        assertEquals("phone", s.id());
        assertTrue("without a slide", s.rests(1));
        assertFalse("it is there already", s.page("radar phone"));
        assertTrue(s.page("map"));
        assertEquals("none of its pages: the first", "camera", s.id());
        s.page("phone");
        assertTrue(s.page(""));
        assertEquals("camera", s.id());
    }

    /** Home comes back in the middle of a slide. */
    @Test
    public void aPageAtOnceEndsTheSlide() {
        s.turn(1);
        assertTrue(s.page("phone"));
        assertTrue(s.rests(1));
    }

    /** Upright both stand beside each other, so there are no pages for a while. */
    @Test
    public void thePageStaysWhileThereAreNone() {
        s.turn(1);
        s.set(NONE);
        assertEquals("", s.id());
        assertEquals(0, s.count());
        assertFalse(s.rests(0));
        s.set(BOTH);
        assertEquals("phone", s.id());
        assertTrue("the slide has ended", s.rests(1));
    }

    /** What is wanted while there are no pages counts when they are back. */
    @Test
    public void aStartWithoutPages() {
        s.turn(1);
        s.set(NONE);
        s.page("");
        s.set(BOTH);
        assertEquals("camera", s.id());
        s.set(NONE);
        s.page("map phone");
        s.set(BOTH);
        assertEquals("phone", s.id());
    }

    @Test
    public void whatIsLeftIsSeenWhenAPageGoes() {
        s.turn(1);
        s.set(Collections.singletonList("camera"));
        assertEquals("camera", s.id());
        assertEquals(0, s.next());
        s.set(BOTH);
        assertEquals("camera", s.id());
        s.set(Arrays.asList("map", "camera"));
        assertEquals("the present page has another place now", 1, s.current());
    }

    @Test
    public void oneSwipeForEachTouch() {
        s.down(200, 100);
        assertEquals(0, s.moved(170, 100, LEAST));
        assertEquals(-1, s.moved(150, 100, LEAST));
        assertEquals(0, s.moved(20, 100, LEAST));
        s.down(200, 100);
        assertEquals(1, s.moved(250, 100, LEAST));
    }

    /** Two fingers belong to the map, also when one of them has gone again. */
    @Test
    public void twoFingersNeverTurnThePage() {
        s.down(200, 100);
        s.secondFinger();
        assertEquals(0, s.moved(20, 100, LEAST));
    }

    @Test
    public void onePageHasNoSwipe() {
        s.set(Collections.singletonList("phone"));
        s.down(200, 100);
        assertEquals(0, s.moved(20, 100, LEAST));
    }
}
