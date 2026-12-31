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

import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.home.HomePlan.Box;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

import org.junit.Test;

import java.util.EnumSet;
import java.util.Set;

public class HomePlanTest {
    private static final Set<Place> ALL = EnumSet.allOf(Place.class);
    /** Width and height in pixels, density times 100. */
    private static final int[][] SCREENS = {
            {800, 480, 100}, {800, 480, 133}, {800, 480, 150}, {1024, 600, 100}, {1024, 600, 133}, {1024, 600, 200},
            {1280, 480, 100}, {1280, 720, 100}, {1280, 720, 150}, {1280, 720, 200}, {1280, 612, 100}, {1280, 800, 133},
            {1560, 720, 150}, {1920, 720, 150}, {1920, 1080, 100}, {1920, 1080, 200}, {1920, 1080, 300},
            {2000, 1200, 200}, {480, 800, 100}, {600, 1024, 100}, {720, 1280, 150}, {768, 1024, 100}, {1080, 1920, 200},
            {1080, 1920, 150}, {1200, 1920, 200}, {480, 480, 150},
    };

    private static HomePlan plan(int w, int h, float density, Set<Place> shown, boolean right, boolean window) {
        return HomePlan.of(w, h, density, shown, right, window ? View360.WINDOW_WIDTH : 0,
                window ? View360.WINDOW_HEIGHT : 0);
    }

    /** All choices of the five places that can be switched off. */
    private static Set<Place> choice(int bits) {
        Set<Place> out = EnumSet.of(Place.BIG);
        for (Place p : Place.values()) {
            if (p != Place.BIG && (bits & 1 << p.ordinal()) != 0) out.add(p);
        }
        return out;
    }

    @Test
    public void theDrawingOn1280x720() {
        HomePlan p = plan(1280, 720, 1, ALL, false, false);
        assertBox(p.dock, 0, 0, 84, 720);
        assertBox(p.strip, 84, 0, 1184, 62);
        assertBox(p.content, 84, 62, 1184, 646);
        assertBox(p.rail, 8, 8, 64, 700);
        assertBox(p.front, 0, 0, 586, 147);
        assertBox(p.box(Place.WEATHER), 0, 0, 193, 147);
        assertBox(p.box(Place.SPEED), 193, -51, 393, 201);
        assertBox(p.box(Place.OBD), 598, 0, 586, 147);
        assertBox(p.box(Place.BIG), 0, 159, 586, 487);
        assertBox(p.box(Place.PHONE), 598, 159, 287, 487);
        assertBox(p.box(Place.CAMERA), 897, 159, 287, 487);
        assertFalse(p.windowFits);
    }

    @Test
    public void roomForTheWindowOfThe360App() {
        HomePlan p = plan(1280, 720, 1, ALL, false, true);
        assertBox(p.front, 0, 0, 540, 147);
        assertBox(p.box(Place.WEATHER), 0, 0, 170, 147);
        // The ring: on the screen its middle is at 354, 112.
        assertBox(p.box(Place.SPEED), 170, -51, 370, 201);
        assertBox(p.box(Place.OBD), 552, 0, 632, 147);
        assertBox(p.box(Place.BIG), 0, 159, 540, 487);
        assertBox(p.box(Place.PHONE), 552, 159, 256, 487);
        assertBox(p.box(Place.CAMERA), 820, 159, 364, 487);
        assertTrue(p.windowFits);
        // On the screen the window ends inside the card, and both can be moved over each other.
        assertEquals(904, p.content.left + p.box(Place.CAMERA).left);
        assertEquals(1268, p.content.left + p.box(Place.CAMERA).right());
        assertEquals(221, p.content.top + p.box(Place.CAMERA).top);
        assertEquals(708, p.content.top + p.box(Place.CAMERA).bottom());
    }

    /** With the bars of Android there is no room for it; then the drawing counts. */
    @Test
    public void withoutRoomForTheWindowTheDrawingCounts() {
        for (int[] s : new int[][]{{1280, 612, 100}, {1280, 720, 200}, {1024, 600, 100}, {800, 480, 100}}) {
            HomePlan with = plan(s[0], s[1], s[2] / 100f, ALL, false, true);
            HomePlan without = plan(s[0], s[1], s[2] / 100f, ALL, false, false);
            for (Place p : ALL) same(with.box(p), without.box(p));
            same(with.front, without.front);
            assertFalse(with.windowFits);
        }
        // On a big screen it fits without any change.
        assertTrue(plan(1920, 1080, 1, ALL, false, true).windowFits);
        same(plan(1920, 1080, 1, ALL, false, true).box(Place.BIG), plan(1920, 1080, 1, ALL, false, false).box(Place.BIG));
        // Portrait never has it.
        assertFalse(plan(720, 1280, 1, EnumSet.of(Place.OBD), false, true).windowFits);
    }

    @Test
    public void everyScreenAndChoiceIsFilledWithoutOverlap() {
        for (int[] s : SCREENS) {
            for (int bits = 0; bits < 64; bits++) {
                if ((bits & 1 << Place.BIG.ordinal()) != 0) continue;
                for (boolean right : new boolean[]{true, false}) {
                    for (boolean window : new boolean[]{true, false}) check(s, choice(bits), right, window);
                }
            }
        }
    }

    private static void check(int[] s, Set<Place> shown, boolean right, boolean window) {
        float d = s[2] / 100f;
        String name = s[0] + "x" + s[1] + "@" + d + " " + shown + " right=" + right + " window=" + window;
        HomePlan p = plan(s[0], s[1], d, shown, right, window);
        Box screen = new Box(0, 0, s[0], s[1]);
        inside(name, p.dock, screen);
        inside(name, p.strip, screen);
        inside(name, p.content, screen);
        apart(name, p.dock, p.strip);
        apart(name, p.dock, p.content);
        apart(name, p.strip, p.content);
        assertTrue(name, Math.min(p.dock.width, p.dock.height) >= 64 * d);
        Box grid = new Box(0, 0, p.content.width, p.gridHeight);
        assertTrue(name, p.gridHeight >= p.content.height);
        for (Place a : Place.values()) {
            Box b = p.box(a);
            if (!shown.contains(a)) {
                assertNull(name, b);
                continue;
            }
            // The ring of the speed reaches up between clock and date, but never over the edge of the screen.
            boolean up = a == Place.SPEED && !p.scrolls();
            inside(name + " " + a, b, up ? new Box(0, -p.content.top, grid.width, grid.height + p.content.top) : grid);
            // One pixel for rounding.
            int narrow = a == Place.WEATHER ? HomePlan.LEAST_WEATHER : HomePlan.LEAST_WIDTH;
            assertTrue(name + " " + a + " width " + b.width, b.width >= narrow * d - 1);
            int least = a == Place.BIG ? HomePlan.LEAST_BIG_HEIGHT : HomePlan.LEAST_HEIGHT;
            assertTrue(name + " " + a + " height " + b.height, b.height >= least * d - 3);
            if (a == Place.SPEED) assertTrue(name + " the ring fits", b.width >= b.height);
            for (Place o : Place.values()) {
                if (o != a && shown.contains(o)) apart(name + " " + a + " " + o, b, p.box(o));
            }
        }
        Box last = p.box(shown.contains(Place.CAMERA) ? Place.CAMERA : shown.contains(Place.PHONE) ? Place.PHONE : Place.BIG);
        assertEquals(name, p.gridHeight, last.bottom());
        // Together the cards fill everything except the gaps.
        assertEquals(name + " area", area(p, shown), (long) p.content.width * p.gridHeight, gaps(p));
    }

    private static long area(HomePlan p, Set<Place> shown) {
        long sum = 0;
        for (Place a : shown) {
            if (p.ownTile(a)) sum += (long) p.box(a).width * p.box(a).height;
        }
        return p.front == null ? sum : sum + (long) p.front.width * p.front.height;
    }

    /** At most three gaps across and five down, of 12 dp at a density of 3. */
    private static double gaps(HomePlan p) {
        return 36.0 * (3 * p.gridHeight + 5 * p.content.width);
    }

    @Test
    public void bothRowsAreInLine() {
        for (int[] s : new int[][]{{800, 480, 100}, {1024, 600, 100}, {1280, 720, 100}, {1280, 720, 150}, {1920, 1080, 150}}) {
            for (boolean right : new boolean[]{true, false}) {
                for (boolean window : new boolean[]{true, false}) {
                    HomePlan p = plan(s[0], s[1], s[2] / 100f, ALL, right, window);
                    Box big = p.box(Place.BIG);
                    Box obd = p.box(Place.OBD);
                    assertEquals(big.left, p.front.left);
                    assertEquals(big.right(), p.front.right());
                    // Weather is left of the ring on both sides of the road, and the ring in the middle of the big place.
                    Box ring = p.box(Place.SPEED);
                    assertEquals(p.front.left, p.box(Place.WEATHER).left);
                    assertEquals(ring.left, p.box(Place.WEATHER).right());
                    assertEquals(big.left + big.width / 2.0, ring.left + ring.height / 2.0, 1.5);
                    assertEquals("the same room for the compass", p.front.right(), ring.right());
                    assertEquals(obd.left, p.box(right ? Place.CAMERA : Place.PHONE).left);
                    assertEquals(obd.right(), p.box(right ? Place.PHONE : Place.CAMERA).right());
                    assertFalse(p.scrolls());
                }
            }
        }
    }

    @Test
    public void aNeighbourTakesTheRoom() {
        int w = 1184;
        assertEquals(586, without(Place.WEATHER).front.width);
        assertEquals("the ring stays", 193, without(Place.WEATHER).box(Place.SPEED).left);
        assertEquals(586, without(Place.SPEED).box(Place.WEATHER).width);
        assertEquals(w, without(Place.SPEED, Place.WEATHER).box(Place.OBD).width);
        assertNull(without(Place.SPEED, Place.WEATHER).front);
        assertEquals(w, without(Place.OBD).front.width);
        assertEquals("the ring stays", 193, without(Place.OBD).box(Place.SPEED).left);
        assertEquals(w, without(Place.OBD).box(Place.SPEED).right());
        assertEquals(w, without(Place.OBD, Place.SPEED).box(Place.WEATHER).width);
        assertEquals(646, without(Place.OBD, Place.SPEED, Place.WEATHER).box(Place.BIG).height);
        assertEquals(586, without(Place.CAMERA).box(Place.PHONE).width);
        assertEquals(586, without(Place.PHONE).box(Place.CAMERA).width);
        assertEquals(586, without(Place.PHONE).box(Place.BIG).width);
        assertEquals(w, without(Place.CAMERA, Place.PHONE).box(Place.BIG).width);
        // The big place is fixed, whatever the choice says.
        assertBox(plan(1280, 720, 1, EnumSet.noneOf(Place.class), false, true).box(Place.BIG), 0, 0, w, 646);
    }

    /** The window of the 360 app is parked by hand, so the place under it must not move when another card is hidden. */
    @Test
    public void thePlaceOfTheWindowStaysWhateverIsHidden() {
        for (int bits = 0; bits < 64; bits++) {
            Set<Place> shown = choice(bits);
            shown.add(Place.CAMERA);
            for (boolean right : new boolean[]{true, false}) {
                HomePlan p = plan(1280, 720, 1, shown, right, true);
                Box camera = p.box(Place.CAMERA);
                assertTrue(p.windowFits);
                assertEquals(right ? 0 : 820, camera.left);
                assertEquals(364, camera.width);
                assertEquals(646, camera.bottom());
                boolean low = shown.contains(Place.WEATHER) || shown.contains(Place.SPEED) || shown.contains(Place.OBD);
                assertEquals(low ? 487 : 646, camera.height);
            }
        }
        Set<Place> noPhone = EnumSet.complementOf(EnumSet.of(Place.PHONE));
        HomePlan p = plan(1280, 720, 1, noPhone, false, true);
        assertBox(p.box(Place.BIG), 0, 159, 808, 487);
        assertBox(p.box(Place.OBD), 552, 0, 632, 147);
    }

    private static HomePlan without(Place... hidden) {
        Set<Place> shown = EnumSet.allOf(Place.class);
        for (Place p : hidden) shown.remove(p);
        return plan(1280, 720, 1, shown, false, false);
    }

    @Test
    public void theMenuIsOnTheSideOfTheDriver() {
        HomePlan left = plan(1280, 720, 1, ALL, false, false);
        HomePlan right = plan(1280, 720, 1, ALL, true, false);
        assertEquals(1280, right.dock.right());
        assertEquals(0, left.dock.left);
        // Mirrored: the big place stays beside the menu.
        assertEquals(right.content.width, right.box(Place.BIG).right());
        assertEquals(0, right.box(Place.CAMERA).left);
        assertEquals(left.box(Place.BIG).width, right.box(Place.BIG).width);
    }

    @Test
    public void portraitKeepsTheOrder() {
        for (int[] s : new int[][]{{600, 1024, 100}, {1080, 1920, 200}, {480, 800, 100}}) {
            HomePlan p = plan(s[0], s[1], s[2] / 100f, ALL, false, true);
            assertFalse(p.landscape);
            assertFalse(p.scrolls());
            assertEquals(s[1], p.dock.bottom());
            inside("ring", p.box(Place.SPEED), p.front);
            inside("weather", p.box(Place.WEATHER), p.front);
            assertTrue(p.box(Place.WEATHER).bottom() < p.box(Place.OBD).top);
            assertTrue(p.box(Place.OBD).bottom() < p.box(Place.BIG).top);
            assertTrue(p.box(Place.BIG).bottom() < p.box(Place.PHONE).top);
            assertEquals(p.box(Place.PHONE).top, p.box(Place.CAMERA).top);
        }
    }

    @Test
    public void aSmallScreenScrollsAndKnowsWhatIsVisible() {
        HomePlan p = plan(800, 480, 1.5f, ALL, false, false);
        assertTrue(p.scrolls());
        assertTrue(p.onScreen(Place.WEATHER, 0));
        assertFalse(p.onScreen(Place.CAMERA, 0));
        int end = p.gridHeight - p.content.height;
        assertTrue(p.onScreen(Place.CAMERA, end));
        assertFalse(p.onScreen(Place.WEATHER, end));
        assertFalse(without(Place.PHONE).onScreen(Place.PHONE, 0));
    }

    @Test
    public void strangeSizesDoNotFail() {
        for (int w : new int[]{0, 1, 90, 200, 5000}) {
            for (int h : new int[]{0, 1, 90, 200, 5000}) {
                HomePlan p = plan(w, h, 2, ALL, true, true);
                for (Place a : ALL) {
                    assertNotNull(p.box(a));
                    assertTrue(p.box(a).width >= 0 && p.box(a).height > 0);
                }
            }
        }
    }

    private static void assertBox(Box b, int left, int top, int width, int height) {
        assertEquals(left + " " + top + " " + width + " " + height, b.left + " " + b.top + " " + b.width + " " + b.height);
    }

    private static void same(Box a, Box b) {
        assertBox(a, b.left, b.top, b.width, b.height);
    }

    private static void inside(String name, Box in, Box out) {
        assertTrue(name, in.left >= out.left && in.top >= out.top && in.right() <= out.right()
                && in.bottom() <= out.bottom());
    }

    private static void apart(String name, Box a, Box b) {
        assertTrue(name, a.right() <= b.left || b.right() <= a.left || a.bottom() <= b.top || b.bottom() <= a.top);
    }
}
