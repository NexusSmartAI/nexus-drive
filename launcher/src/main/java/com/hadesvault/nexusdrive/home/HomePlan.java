/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Works out where everything on the home screen goes, for any screen size. Free of Android types.
 * Landscape: the menu is a rail over the whole height; beside it the top bar, a low row with weather, speed and car data,
 * and a high row with the big place, the phone app and the camera. Weather and speed share one tile, the front. It is as wide
 * as the big place, and car data is as wide as phone and camera, so that the gaps of both rows are in line.
 * The speed is a ring in the middle of the front, so also in the middle of the big place. It is higher than its tile and
 * reaches up between the clock and the date. Weather has the room on its left, the compass the room on its right.
 * Portrait and very small screens: the same order in four rows, which scroll when they do not fit.
 * A place that is switched off leaves its room to its neighbours.
 */
final class HomePlan {
    /** The fixed places, in reading order. BIG holds Radar and map as two pages, so it is always there. */
    enum Place { WEATHER, SPEED, OBD, BIG, PHONE, CAMERA }

    /** The least size of a card, in dp, that still holds a value, or a sentence of three lines and its action. */
    static final int LEAST_WIDTH = 144;
    /** Weather needs only a sign and a short number. */
    static final int LEAST_WEATHER = 88;
    static final int LEAST_HEIGHT = 100;
    /** The big place has the names of its pages above the card. */
    static final int NAMES_HEIGHT = 64;
    static final int LEAST_BIG_HEIGHT = LEAST_HEIGHT + NAMES_HEIGHT;
    /** The high row is so many times higher than the low one. */
    private static final double ROWS = 3.3;
    /** Beside the window of a 360 app: the least that the others keep, in dp. */
    private static final int LEAST_BIG = 240;
    private static final int LEAST_PHONE = 200;
    private static final int LEAST_TOP = 100;
    /** What the big place gives of the room that the camera needs more; the phone gives the rest. */
    private static final double BIG_GIVES = 0.6;

    static final class Box {
        final int left;
        final int top;
        final int width;
        final int height;

        Box(int left, int top, int width, int height) {
            this.left = left;
            this.top = top;
            this.width = Math.max(0, width);
            this.height = Math.max(0, height);
        }

        int right() {
            return left + width;
        }

        int bottom() {
            return top + height;
        }
    }

    final boolean landscape;
    final Box strip;
    final Box dock;
    /** The menu as it is drawn. For the finger the whole dock counts. */
    final Box rail;
    /** The window on the cards. */
    final Box content;
    /** Height of all cards together; more than content.height when they scroll. */
    final int gridHeight;
    /** The camera card is at least as big as the wanted window. */
    final boolean windowFits;

    /** The tile that weather and speed share, measured like box(); null without both. */
    Box front;

    private final Map<Place, Box> places = new EnumMap<>(Place.class);
    private final float density;
    private final int gap;

    /**
     * @param shown        places with a card; BIG counts in any case
     * @param windowWidth  the window of a 360 app in pixels, for which the camera card should have room; 0 for none
     */
    static HomePlan of(int width, int height, float density, Set<Place> shown, boolean dockRight, int windowWidth,
            int windowHeight) {
        return new HomePlan(width, height, density, shown, dockRight, windowWidth, windowHeight);
    }

    private HomePlan(int w, int h, float density, Set<Place> shown, boolean dockRight, int windowWidth, int windowHeight) {
        this.density = density;
        landscape = w >= h;
        float shortSide = Math.min(w, h) / density;
        gap = dp(shortSide < 520 ? 8 : 12);
        int side = dp(shortSide < 520 ? 72 : 84);
        int stripHeight = dp(shortSide < 400 ? 48 : 62);
        if (landscape) {
            dock = new Box(dockRight ? w - side : 0, 0, side, h);
            content = new Box(dockRight ? gap : side, stripHeight, w - side - gap, h - stripHeight - gap);
        } else {
            dock = new Box(gap, h - side, w - 2 * gap, side);
            content = new Box(gap, stripHeight, w - 2 * gap, h - stripHeight - side);
        }
        strip = new Box(content.left, 0, content.width, stripHeight);
        // Beside the cards it ends in one line with them and leaves a small edge to the screen.
        int edge = dp(8);
        rail = landscape ? new Box(dock.left + (dockRight ? gap : edge), edge, dock.width - gap - edge, h - edge - gap)
                : new Box(dock.left, dock.top + gap / 2, dock.width, dock.height - gap / 2 - dp(4));
        if (landscape && twoRows(shown, windowWidth, windowHeight)) gridHeight = content.height;
        else gridHeight = fourRows(shown);
        Box camera = places.get(Place.CAMERA);
        windowFits = windowWidth > 0 && camera != null && gridHeight <= content.height && camera.width >= windowWidth
                && camera.height >= windowHeight;
        if (landscape && dockRight) mirror();
    }

    /**
     * Where a card goes, measured from the top left corner of the cards; null when the place is switched off. The speed ring
     * is as wide as the card of the speed is high, and stands at its left end. In two rows this card begins above the others.
     */
    Box box(Place place) {
        return places.get(place);
    }

    /** Whether the card has a tile of its own, and not a part of the front. */
    boolean ownTile(Place place) {
        if (place == Place.SPEED) return false;
        return place != Place.WEATHER || front == null || places.get(place).bottom() <= front.top
                || places.get(place).top >= front.bottom();
    }

    boolean scrolls() {
        return gridHeight > content.height;
    }

    /** Whether any part of a card can be seen when the cards are scrolled down by scrollY. */
    boolean onScreen(Place place, int scrollY) {
        Box b = places.get(place);
        return b != null && b.bottom() > scrollY && b.top < scrollY + content.height;
    }

    /** @return false when the cards would get too small; then nothing has been placed */
    private boolean twoRows(Set<Place> shown, int windowWidth, int windowHeight) {
        int half = (content.width - gap) / 2;
        int quarter = (half - gap) / 2;
        boolean low = shown.contains(Place.WEATHER) || shown.contains(Place.SPEED) || shown.contains(Place.OBD);
        int high = content.height;
        if (low) {
            high = (int) Math.round((content.height - gap) * ROWS / (ROWS + 1));
            high = Math.min(high, content.height - gap - dp(LEAST_HEIGHT));
        }
        if (quarter < dp(LEAST_WIDTH) || high < dp(LEAST_BIG_HEIGHT)) return false;

        boolean phone = shown.contains(Place.PHONE);
        // The right half starts here; it moves only to make room for the window.
        int split = content.width - half;
        int camera = phone ? quarter : half;
        boolean fits = false;
        if (windowWidth > 0 && shown.contains(Place.CAMERA)) {
            // Worked out as if all cards were there: the window is parked, so its card stays where it is whatever is hidden.
            int wide = Math.max(quarter, windowWidth);
            int tall = Math.max(high, windowHeight);
            int right = half + (int) Math.round((wide - quarter) * BIG_GIVES);
            boolean room = right - gap - wide >= Math.min(quarter, dp(LEAST_PHONE))
                    && content.width - gap - right >= Math.min(half, dp(LEAST_BIG));
            boolean above = !low || content.height - gap - tall >= dp(LEAST_TOP);
            fits = room && above && tall <= content.height;
            if (fits) {
                split = content.width - right;
                camera = wide;
                high = tall;
            }
        }
        int top = content.height - high;
        if (low) lowRow(shown, split, top - gap);
        if (shown.contains(Place.SPEED)) {
            if (!frontRow(shown.contains(Place.WEATHER), split - gap, dp(11) - content.top, top - gap + dp(3))) return false;
        } else if (front != null) {
            put(Place.WEATHER, 0, 0, front.width, front.height);
        }
        // Without the phone the big place reaches up to the camera. The low row stays, so that car data can still be read.
        highRow(shown, fits && !phone ? content.width - camera : split, camera, top, high);
        return true;
    }

    private void lowRow(Set<Place> shown, int split, int height) {
        boolean weather = shown.contains(Place.WEATHER);
        boolean speed = shown.contains(Place.SPEED);
        boolean obd = shown.contains(Place.OBD);
        boolean both = obd && (weather || speed);
        if (weather || speed) front = new Box(0, 0, both ? split - gap : content.width, height);
        if (obd) put(Place.OBD, both ? split : 0, 0, content.width, height);
    }

    /**
     * Weather and speed in the front. Without car data the front is wider, but the ring stays above the big place.
     *
     * @param big  width of the big place
     * @param from upper end of the ring
     * @param to   its lower end
     * @return false when there is no room for the ring beside the weather
     */
    private boolean frontRow(boolean weather, int big, int from, int to) {
        int side = Math.min(to - from, 2 * (big / 2 - dp(weather ? LEAST_WEATHER : 0)));
        if (side < dp(LEAST_HEIGHT) - 2) return false;
        int left = big / 2 - side / 2;
        if (weather) put(Place.WEATHER, 0, front.top, left, front.height);
        put(Place.SPEED, left, to - side, front.width, side);
        return true;
    }

    private void highRow(Set<Place> shown, int split, int cameraWidth, int top, int height) {
        boolean phone = shown.contains(Place.PHONE);
        boolean camera = shown.contains(Place.CAMERA);
        put(Place.BIG, 0, top, phone || camera ? split - gap : content.width, height);
        if (phone) put(Place.PHONE, split, top, camera ? content.width - cameraWidth - gap : content.width, height);
        if (camera) put(Place.CAMERA, content.width - cameraWidth, top, content.width, height);
    }

    /** @return the height of all rows */
    private int fourRows(Set<Place> shown) {
        List<Row> rows = new ArrayList<>();
        row(rows, shown, Place.WEATHER, Place.SPEED, 112, 1);
        row(rows, shown, Place.OBD, null, 112, 1);
        row(rows, shown, Place.BIG, null, 200, 3.3);
        row(rows, shown, Place.PHONE, Place.CAMERA, 170, 2.7);
        int need = -gap;
        double shares = 0;
        for (Row r : rows) {
            need += dp(r.least) + gap;
            shares += r.share;
        }
        int spare = Math.max(0, content.height - need);
        int y = 0;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int height = dp(r.least) + (int) (spare * r.share / shares);
            // The last row takes what the rounding left.
            if (i == rows.size() - 1) height = Math.max(height, content.height - y);
            if (r.first == Place.WEATHER || r.first == Place.SPEED) frontInside(shown, r, y, height);
            else if (r.second == null) put(r.first, 0, y, content.width, height);
            else pair(r.first, r.second, 0, y, content.width, height);
            y += height + gap;
        }
        return Math.max(0, y - gap);
    }

    /** The front in four rows: the ring stays inside, because there is no place for it above. */
    private void frontInside(Set<Place> shown, Row r, int y, int height) {
        // On a very narrow screen weather has a row and a tile of its own.
        if (front == null || r.first == Place.SPEED) front = new Box(0, y, content.width, height);
        boolean alone = r.second == null;
        if (alone) put(r.first, 0, y, content.width, height);
        if (alone && r.first == Place.WEATHER) return;
        int around = dp(6);
        frontRow(!alone, content.width, y + around, y + height - around);
    }

    /** One row for both, or for the one that is shown; on a very narrow screen one row for each. */
    private void row(List<Row> rows, Set<Place> shown, Place first, Place second, int least, double share) {
        boolean one = first == Place.BIG || shown.contains(first);
        boolean two = second != null && shown.contains(second);
        int need = first == Place.WEATHER ? 2 * LEAST_WEATHER + LEAST_HEIGHT : 2 * LEAST_WIDTH;
        if (one && two && content.width - gap >= dp(need)) {
            rows.add(new Row(first, second, least, share));
            return;
        }
        if (one) rows.add(new Row(first, null, least, share));
        if (two) rows.add(new Row(second, null, least, share));
    }

    private static final class Row {
        final Place first;
        final Place second;
        final int least;
        final double share;

        Row(Place first, Place second, int least, double share) {
            this.first = first;
            this.second = second;
            this.least = least;
            this.share = share;
        }
    }

    private void pair(Place first, Place second, int left, int top, int right, int height) {
        int width = (right - left - gap) / 2;
        put(first, left, top, left + width, height);
        put(second, left + width + gap, top, right, height);
    }

    private void put(Place place, int left, int top, int right, int height) {
        places.put(place, new Box(left, top, right - left, height));
    }

    /** The tiles change sides; what is in the front keeps its order, so that right and left of the car stay as they are. */
    private void mirror() {
        int moved = front == null ? 0 : content.width - front.right();
        for (Map.Entry<Place, Box> e : places.entrySet()) {
            Box b = e.getValue();
            boolean inFront = e.getKey() == Place.WEATHER || e.getKey() == Place.SPEED;
            e.setValue(new Box(inFront ? b.left + moved : content.width - b.right(), b.top, b.width, b.height));
        }
        if (front != null) front = new Box(moved, front.top, front.width, front.height);
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
