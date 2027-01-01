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
 * Landscape: the menu is a rail over the whole height; beside it the top bar, a low row with the front (weather, speed and
 * compass in one tile) and the car data, both of the same width, and a high row with the big place (Radar and map as pages)
 * and the side tile (360 view and phone as pages).
 * Portrait and very small screens: the same order, one below the other, which scrolls when it does not fit. There the side tile
 * is wide, so it shows its two cards beside each other instead of as pages.
 * A place that is switched off leaves its room to its neighbour.
 */
final class HomePlan {
    /** The fixed places, in reading order. BIG always has Radar, so it is always there. */
    enum Place { WEATHER, SPEED, OBD, BIG, SIDE }

    /** The least size of a card, in dp, that still holds a value, or a sentence of three lines and its action. */
    static final int LEAST_WIDTH = 144;
    /** Weather needs only a sign and a short number. */
    static final int LEAST_WEATHER = 88;
    static final int LEAST_HEIGHT = 100;
    /** The big place has the names of its pages at one side of the card. */
    static final int LEAST_BIG = LEAST_WIDTH + BigPlan.AROUND + BigPlan.NAMES;
    static final int LEAST_BIG_HEIGHT = LEAST_HEIGHT + 2 * BigPlan.INSET;
    /** With a lower high row the drawings in it would be blots, so the cards scroll instead. */
    private static final int LEAST_HIGH = 240;
    /** On 1280x720 the low row is 128 and the high one 504. */
    private static final double ROWS = 504.0 / 128;
    /** What the side tile takes of the width: 364 of 1184, as wide as the window of the 360 app. */
    private static final double SIDE = 364.0 / 1184;
    /** What the weather takes of the front, 171 of 587. */
    private static final double WEATHER = 171.0 / 587;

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
    /** The side tile is at least as big as the wanted window. */
    final boolean windowFits;
    /** The menu is at the right, and the order of the tiles is turned round. */
    final boolean mirrored;
    /** The side tile has room for its two cards beside each other. */
    final boolean sideBySide;

    /** The tile that weather and speed share, measured like box(); null without both. */
    Box front;

    private final Map<Place, Box> places = new EnumMap<>(Place.class);
    private final float density;
    /** Between the big place and the side tile, and at the edge of the screen. */
    private final int gap;
    /** Between all other tiles. */
    private final int thin;

    /**
     * @param shown        places with a card; BIG counts in any case
     * @param windowWidth  the window of a 360 app in pixels, for which the side tile should have room; 0 for none
     */
    static HomePlan of(int width, int height, float density, Set<Place> shown, boolean dockRight, int windowWidth,
            int windowHeight) {
        return new HomePlan(width, height, density, shown, dockRight, windowWidth, windowHeight);
    }

    private HomePlan(int w, int h, float density, Set<Place> shown, boolean dockRight, int windowWidth, int windowHeight) {
        this.density = density;
        landscape = w >= h;
        mirrored = landscape && dockRight;
        float shortSide = Math.min(w, h) / density;
        boolean small = shortSide < 520;
        gap = dp(small ? 8 : 12);
        thin = dp(small ? 8 : 10);
        int edge = dp(8);
        int side = dp(small ? 72 : 84);
        int stripHeight = dp(shortSide < 400 ? 48 : small ? 52 : 62);
        int top = stripHeight + (small ? 0 : edge);
        if (landscape) {
            dock = new Box(dockRight ? w - side : 0, 0, side, h);
            content = new Box(dockRight ? gap : side, top, w - side - gap, h - top - edge);
        } else {
            dock = new Box(gap, h - side, w - 2 * gap, side);
            content = new Box(gap, top, w - 2 * gap, h - top - side);
        }
        strip = new Box(content.left, 0, content.width, stripHeight);
        // Beside the cards it ends in one line with them and leaves a small edge to the screen.
        rail = landscape ? new Box(dock.left + (dockRight ? gap : edge), edge, dock.width - gap - edge, h - 2 * edge)
                : new Box(dock.left, dock.top + gap / 2, dock.width, dock.height - gap / 2 - dp(4));
        boolean two = landscape && twoRows(shown, windowWidth, windowHeight);
        gridHeight = two ? content.height : rows(shown);
        sideBySide = !two && content.width - gap >= 2 * dp(LEAST_WIDTH);
        Box tile = places.get(Place.SIDE);
        windowFits = two && windowWidth > 0 && tile != null && tile.width >= windowWidth && tile.height >= windowHeight;
        if (mirrored) mirror();
    }

    /** Where a card goes, measured from the top left corner of the cards; null when the place is switched off. */
    Box box(Place place) {
        return places.get(place);
    }

    /** Whether the card has a tile of its own, and not a part of the front. */
    boolean ownTile(Place place) {
        return place != Place.SPEED && (place != Place.WEATHER || places.get(place).top != front.top);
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
        boolean front = shown.contains(Place.WEATHER) || shown.contains(Place.SPEED);
        boolean obd = shown.contains(Place.OBD);
        int high = content.height;
        if (front || obd) {
            int cards = content.height - thin;
            int low = Math.max(dp(LEAST_HEIGHT), (int) Math.round(cards / (ROWS + 1)));
            high = cards - low;
        }
        int half = (content.width - thin) / 2;
        int wide = (int) Math.round(content.width * SIDE);
        // The window is a number of pixels. The tile grows to its width where the big place can spare that, and always does so in
        // the same way: the window is parked by hand, so the place under it must not depend on what else is switched off.
        if (windowWidth > wide && high >= windowHeight && content.width - gap - windowWidth >= content.width / 2) wide = windowWidth;
        if (wide < dp(LEAST_WIDTH) || content.width - gap - wide < dp(LEAST_BIG) || half < dp(LEAST_WEATHER + LEAST_WIDTH)
                || high < dp(LEAST_HIGH)) return false;

        int low = content.height - high - thin;
        if (front) front(shown, 0, obd ? half : content.width, low);
        if (obd) put(Place.OBD, front ? content.width - half : 0, 0, content.width, low);
        boolean side = shown.contains(Place.SIDE);
        int top = content.height - high;
        put(Place.BIG, 0, top, side ? content.width - wide - gap : content.width, high);
        if (side) put(Place.SIDE, content.width - wide, top, content.width, high);
        return true;
    }

    /** Weather and speed in one tile, or the one that is shown over all of it. */
    private void front(Set<Place> shown, int y, int width, int height) {
        front = new Box(0, y, width, height);
        boolean weather = shown.contains(Place.WEATHER);
        if (!shown.contains(Place.SPEED)) {
            put(Place.WEATHER, 0, y, width, height);
            return;
        }
        // A narrow front has no compass, so there is more room for the words below the weather.
        double share = width < dp(320) ? 0.37 : WEATHER;
        int end = weather ? Math.max(dp(LEAST_WEATHER), (int) Math.round(width * share)) : 0;
        if (weather) put(Place.WEATHER, 0, y, end, height);
        put(Place.SPEED, end, y, width, height);
    }

    /** One below the other. @return the height of all rows */
    private int rows(Set<Place> shown) {
        List<Row> rows = new ArrayList<>();
        boolean weather = shown.contains(Place.WEATHER);
        boolean speed = shown.contains(Place.SPEED);
        // On a very narrow screen weather has a row and a tile of its own.
        boolean apart = weather && speed && content.width < dp(LEAST_WEATHER + LEAST_WIDTH);
        if (apart) rows.add(new Row(Place.WEATHER, 112, 1));
        if (speed || weather) rows.add(new Row(speed ? Place.SPEED : Place.WEATHER, 112, 1));
        if (shown.contains(Place.OBD)) rows.add(new Row(Place.OBD, 112, 1));
        rows.add(new Row(Place.BIG, 220, ROWS));
        // As pages its cards have the dots below them.
        boolean pages = content.width - gap < 2 * dp(LEAST_WIDTH);
        if (shown.contains(Place.SIDE)) rows.add(new Row(Place.SIDE, pages ? 222 : 170, 2.7));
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
            boolean alone = r.place != Place.SPEED && r.place != Place.WEATHER || apart && r.place == Place.WEATHER;
            if (alone) {
                put(r.place, 0, y, content.width, height);
            } else if (apart) {
                front = new Box(0, y, content.width, height);
                put(Place.SPEED, 0, y, content.width, height);
            } else {
                front(shown, y, content.width, height);
            }
            y += height + gap;
        }
        return Math.max(0, y - gap);
    }

    private static final class Row {
        final Place place;
        final int least;
        final double share;

        Row(Place place, int least, double share) {
            this.place = place;
            this.least = least;
            this.share = share;
        }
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
