/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.hadesvault.nexusdrive.home.HomePlan.Box;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class FirstPlanTest {
    private static final int[] SOUND = {1};
    private static final int[] TRIAL = {2, 1, 1};

    private static void at(Box b, int left, int top, int width, int height) {
        assertEquals(left + "," + top + "," + width + "," + height, b.left + "," + b.top + "," + b.width + "," + b.height);
    }

    @Test
    public void asOnTheSamples() {
        FirstPlan p = FirstPlan.of(1280, 720, 1, TRIAL, false);
        assertFalse(p.scrolls);
        at(p.tiles.get(0), 12, 78, 622, 266);
        at(p.tiles.get(1), 646, 78, 305, 266);
        at(p.tiles.get(2), 963, 78, 305, 266);
        for (int i = 0; i < 4; i++) at(p.tiles.get(3 + i), 12 + 317 * i, 356, 305, 266);
        at(p.more, 12, 634, 1256, 73);
        assertNull(p.finish);
    }

    @Test
    public void withoutOtherTilesNoPlaceIsEmpty() {
        FirstPlan p = FirstPlan.of(1280, 720, 1, SOUND, true);
        assertEquals(5, p.tiles.size());
        at(p.tiles.get(0), 12, 78, 622, 266);
        at(p.tiles.get(1), 646, 78, 622, 266);
        at(p.finish, 12, 634, 622, 73);
        at(p.more, 646, 634, 622, 73);
    }

    @Test
    public void everyScreenIsFilledAndNothingOverlaps() {
        int[][] screens = {{1280, 720}, {1024, 600}, {800, 480}, {1920, 720}, {1920, 1080}, {600, 1024}, {480, 800}};
        for (int[] s : screens) {
            for (float dp : new float[]{1, 1.5f, 2}) {
                for (int[] extra : new int[][]{SOUND, TRIAL, {1, 1}, {2, 2, 1, 1, 1}}) {
                    for (boolean setUp : new boolean[]{false, true}) check(FirstPlan.of(s[0], s[1], dp, extra, setUp), s[0], s[1], dp, extra);
                }
            }
        }
    }

    private static void check(FirstPlan p, int w, int h, float dp, int[] extra) {
        List<Box> all = new ArrayList<>(p.tiles);
        assertEquals(extra.length + 4, all.size());
        all.add(p.more);
        if (p.finish != null) all.add(p.finish);
        long area = 0;
        int gap = Math.round(12 * dp);
        for (Box a : all) {
            assertTrue(a.left >= 0 && a.right() <= w);
            assertTrue(a.height >= 64 * dp);
            assertTrue("reached by scrolling", p.scrolls || a.bottom() <= h);
            area += (long) (a.width + gap) * (a.height + gap);
            for (Box b : all) {
                if (a != b) assertTrue(a.right() <= b.left || b.right() <= a.left || a.bottom() <= b.top || b.bottom() <= a.top);
            }
        }
        // With their gaps they cover everything from the first to the last line.
        double whole = (double) (w - gap) * (p.height - Math.round(78 * dp));
        assertEquals(1, area / whole, 0.02);
    }

    @Test
    public void aNoteMovesTheLineOfItsRowOnly() {
        FirstPlan p = FirstPlan.of(1280, 720, 1, TRIAL, false);
        boolean[] note = new boolean[7];
        assertFalse(p.noted(note)[4]);
        note[4] = true;
        boolean[] high = p.noted(note);
        for (int i = 0; i < 7; i++) assertEquals("" + i, i >= 3, high[i]);
    }
}
