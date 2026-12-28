/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HomePlanTest {
    /** Width and height in pixels, density times 100. */
    private static final int[][] SCREENS = {
            {800, 480, 100}, {800, 480, 133}, {800, 480, 150}, {1024, 600, 100}, {1024, 600, 133}, {1280, 480, 100},
            {1280, 720, 100}, {1280, 720, 150}, {1280, 720, 200}, {1280, 800, 133}, {1560, 720, 150},
            {1920, 720, 150}, {1920, 1080, 100}, {1920, 1080, 200}, {1920, 1080, 300}, {2000, 1200, 200},
            {480, 800, 100}, {600, 1024, 100}, {720, 1280, 150}, {768, 1024, 100}, {1080, 1920, 200},
            {1080, 1920, 150}, {1200, 1920, 200},
    };

    @Test
    public void everyScreenIsFilledWithoutOverlap() {
        for (int[] s : SCREENS) {
            for (int count = 0; count <= 6; count++) {
                for (boolean large : new boolean[]{true, false}) {
                    for (boolean right : new boolean[]{true, false}) check(s, count, large, right);
                }
            }
        }
    }

    private static void check(int[] s, int count, boolean hasLarge, boolean right) {
        float d = s[2] / 100f;
        String name = s[0] + "x" + s[1] + "@" + d + " n=" + count + " large=" + hasLarge + " right=" + right;
        HomePlan p = HomePlan.of(s[0], s[1], d, count, hasLarge, right);
        HomePlan.Box screen = new HomePlan.Box(0, 0, s[0], s[1]);
        inside(name, p.dock, screen);
        inside(name, p.strip, screen);
        inside(name, p.content, screen);
        apart(name, p.dock, p.strip);
        apart(name, p.dock, p.content);
        apart(name, p.strip, p.content);
        assertTrue(name, Math.min(p.dock.width, p.dock.height) >= 64 * d);
        if (hasLarge) {
            inside(name, p.large, p.content);
            assertTrue(name, p.large.width >= 200 * d && p.large.height >= 120 * d);
        } else {
            assertNull(name, p.large);
        }
        if (count == 0) {
            assertNull(name, p.side);
            return;
        }
        inside(name, p.side, p.content);
        if (hasLarge) apart(name, p.side, p.large);
        assertFalse(name + ": compact cards must save the scrolling", p.compact && p.scrolls());
        HomePlan.Box grid = new HomePlan.Box(0, 0, p.side.width, p.gridHeight);
        for (int i = 0; i < count; i++) {
            inside(name, p.small[i], grid);
            // One pixel for rounding.
            assertTrue(name + " width " + p.small[i].width, p.small[i].width >= (p.compact ? 160 : 200) * d - 1);
            assertTrue(name + " height " + p.small[i].height, p.small[i].height >= (p.compact ? 84 : 120) * d - 1);
            for (int j = 0; j < i; j++) apart(name, p.small[i], p.small[j]);
        }
    }

    @Test
    public void commonPlayersShowEverythingWithoutScrolling() {
        for (int[] s : new int[][]{{800, 480, 100}, {1024, 600, 100}, {1280, 720, 100}, {1280, 720, 150},
                {1280, 480, 100}, {1920, 1080, 200}, {600, 1024, 100}, {1080, 1920, 200}}) {
            HomePlan p = HomePlan.of(s[0], s[1], s[2] / 100f, 5, true, true);
            assertFalse(s[0] + "x" + s[1], p.scrolls());
            assertFalse(s[0] + "x" + s[1], p.compact);
            assertTrue(s[0] + "x" + s[1], area(p.large) > 1.5 * area(p.small[1]));
        }
    }

    /** The six cards of the default home screen, with hidden bars and with the bars of a floating window. */
    @Test
    public void sixCardsAreVisibleAtOnceOnUsualPlayers() {
        for (int[] s : new int[][]{{1024, 600}, {1280, 720}, {1920, 1080}}) {
            for (int density : new int[]{100, 133, 150, 200}) {
                for (int bars : new int[]{0, 24, 48, 72}) {
                    if (s[0] == 1024 && density == 200) continue;
                    // 320 dpi on 720 lines is large print; the bars leave too little room there.
                    if (s[0] == 1280 && density == 200 && bars > 0) continue;
                    float d = density / 100f;
                    HomePlan p = HomePlan.of(s[0], s[1] - Math.round(bars * d), d, 5, true, true);
                    String name = s[0] + "x" + s[1] + "@" + d + " bars " + bars;
                    assertFalse(name, p.scrolls());
                    for (int i = 0; i < 5; i++) assertTrue(name, p.onScreen(i, 0));
                    assertTrue(name, area(p.large) > 1.5 * area(p.small[1]));
                }
            }
        }
    }

    @Test
    public void compactCardsSaveTheScrollingWhenItIsTight() {
        // Bars that the player does not let us hide (24 + 48 dp), and 1024x600 at 240 dpi with and without them.
        for (int[] s : new int[][]{{800, 408, 100}, {1024, 600, 150}, {1024, 492, 120}}) {
            String name = s[0] + "x" + s[1] + "@" + s[2];
            HomePlan p = HomePlan.of(s[0], s[1], s[2] / 100f, 5, true, true);
            assertTrue(name, p.compact);
            assertFalse(name, p.scrolls());
            for (int i = 0; i < 5; i++) assertTrue(name, p.onScreen(i, 0));
            assertTrue(name, area(p.large) > 1.5 * area(p.small[1]));
        }
    }

    @Test
    public void aSmallScreenScrollsAndKnowsWhatIsVisible() {
        HomePlan p = HomePlan.of(800, 480, 1.5f, 5, true, true);
        assertTrue(p.scrolls());
        assertTrue(p.onScreen(0, 0));
        assertFalse(p.onScreen(4, 0));
        int end = p.gridHeight - p.side.height;
        assertTrue(p.onScreen(4, end));
        assertFalse(p.onScreen(0, end));
    }

    @Test
    public void theDockIsOnTheSideOfTheDriver() {
        HomePlan right = HomePlan.of(1024, 600, 1, 5, true, true);
        HomePlan left = HomePlan.of(1024, 600, 1, 5, true, false);
        assertEquals(1024, right.dock.right());
        assertEquals(0, left.dock.left);
        assertTrue(right.large.left < right.side.left);
        assertTrue(left.large.left > left.side.left);
    }

    @Test
    public void portraitHasTheDockBelow() {
        HomePlan p = HomePlan.of(600, 1024, 1, 5, true, true);
        assertFalse(p.landscape);
        assertEquals(1024, p.dock.bottom());
        assertTrue(p.large.bottom() <= p.side.top);
    }

    @Test
    public void oddPlacesGoToTheFirstCard() {
        HomePlan p = HomePlan.of(1024, 600, 1, 5, true, true);
        assertTrue(p.small[0].width > p.small[1].width);
        assertEquals(p.side.width, p.small[0].width);
    }

    @Test
    public void strangeSizesDoNotFail() {
        for (int w : new int[]{0, 1, 90, 200, 5000}) {
            for (int h : new int[]{0, 1, 90, 200, 5000}) {
                HomePlan p = HomePlan.of(w, h, 2, 6, true, true);
                assertNotNull(p.side);
                assertTrue(p.gridHeight >= 0);
                for (HomePlan.Box b : p.small) assertTrue(b.width >= 0 && b.height > 0);
            }
        }
    }

    private static long area(HomePlan.Box b) {
        return (long) b.width * b.height;
    }

    private static void inside(String name, HomePlan.Box in, HomePlan.Box out) {
        assertTrue(name, in.left >= out.left && in.top >= out.top && in.right() <= out.right()
                && in.bottom() <= out.bottom());
    }

    private static void apart(String name, HomePlan.Box a, HomePlan.Box b) {
        assertTrue(name, a.right() <= b.left || b.right() <= a.left || a.bottom() <= b.top || b.bottom() <= a.top);
    }
}
