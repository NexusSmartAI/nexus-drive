/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

/**
 * Works out where everything on the home screen goes, for any screen size. Free of Android types.
 * Landscape: the dock is a rail on the driver's side, the large card stands beside a grid of small ones.
 * Portrait: the dock lies at the bottom, the large card is above the grid.
 * When the small cards would get smaller than the normal least size, they may get compact; when even that is too much,
 * the grid scrolls instead.
 */
final class HomePlan {
    static final int MIN_CARD_WIDTH = 200;
    static final int MIN_CARD_HEIGHT = 120;
    /** Compact cards: three touch targets wide; one touch target and one line of text high. */
    static final int COMPACT_CARD_WIDTH = 192;
    static final int COMPACT_CARD_HEIGHT = 92;
    /** The least that still holds a value or one short sentence. Used only when the cards would not all be visible. */
    static final int TIGHT_CARD_WIDTH = 160;
    static final int TIGHT_CARD_HEIGHT = 84;
    private static final double CARD_SHAPE = 1.5;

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
    /** All the room for cards. */
    final Box content;
    /** Null when there is no large card. */
    final Box large;
    /** The window on the grid of small cards, or null. */
    final Box side;
    /** Places of the small cards inside the grid, measured from its top left corner. */
    final Box[] small;
    /** Height of the whole grid; more than side.height when it scrolls. */
    final int gridHeight;
    /** The small cards are smaller than MIN_CARD_WIDTH or MIN_CARD_HEIGHT, so that all can be seen at once. */
    final boolean compact;

    private final float density;
    private final int gap;

    static HomePlan of(int width, int height, float density, int smallCount, boolean hasLarge, boolean dockRight) {
        return new HomePlan(width, height, density, smallCount, hasLarge, dockRight);
    }

    private HomePlan(int w, int h, float density, int count, boolean hasLarge, boolean dockRight) {
        this.density = density;
        landscape = w >= h;
        float shortSide = Math.min(w, h) / density;
        gap = dp(shortSide < 520 ? 8 : 12);
        int rail = dp(shortSide < 520 ? 72 : 84);
        int stripHeight = dp(shortSide < 400 ? 48 : 62);
        if (landscape) {
            int left = dockRight ? gap : rail;
            dock = new Box(dockRight ? w - rail : 0, 0, rail, h);
            content = new Box(left, stripHeight, w - rail - gap, h - stripHeight - gap);
        } else {
            dock = new Box(gap, h - rail, w - 2 * gap, rail);
            content = new Box(gap, stripHeight, w - 2 * gap, h - stripHeight - rail);
        }
        strip = new Box(content.left, 0, content.width, stripHeight - gap / 2);
        small = new Box[count];
        if (count == 0) {
            large = hasLarge ? content : null;
            side = null;
            gridHeight = 0;
            compact = false;
            return;
        }

        int along = landscape ? content.width : content.height;
        int[] fit = fit(along, count, hasLarge, dp(MIN_CARD_WIDTH), dp(MIN_CARD_HEIGHT), dp(landscape ? 240 : 170));
        boolean normal = fit != null;
        int leastLarge = dp(landscape ? 200 : 170);
        if (fit == null) {
            fit = fit(along, count, hasLarge, dp(COMPACT_CARD_WIDTH), dp(COMPACT_CARD_HEIGHT), leastLarge);
        }
        if (fit == null) {
            fit = fit(along, count, hasLarge, dp(TIGHT_CARD_WIDTH), dp(TIGHT_CARD_HEIGHT), leastLarge);
        }
        compact = !normal && fit != null;
        int bestColumns = fit == null ? 0 : fit[0];
        int bestSide = fit == null ? 0 : fit[1];

        boolean scrolls = fit == null;
        if (scrolls) {
            bestSide = !hasLarge ? along
                    : landscape ? Math.min(along / 2, Math.max(dp(MIN_CARD_WIDTH), along * 42 / 100))
                    : along / 2;
        }
        if (!hasLarge) {
            large = null;
            side = content;
        } else if (landscape) {
            int largeWidth = content.width - gap - bestSide;
            // The large card keeps away from the dock, so that the small ones are close to the driver.
            large = new Box(dockRight ? content.left : content.left + bestSide + gap, content.top,
                    largeWidth, content.height);
            side = new Box(dockRight ? content.left + largeWidth + gap : content.left, content.top,
                    bestSide, content.height);
        } else {
            int largeHeight = content.height - gap - bestSide;
            large = new Box(content.left, content.top, content.width, largeHeight);
            side = new Box(content.left, content.top + largeHeight + gap, content.width, bestSide);
        }
        if (scrolls) {
            bestColumns = Math.max(1, Math.min(count, (side.width + gap) / (dp(MIN_CARD_WIDTH) + gap)));
        }
        int rows = rows(count, bestColumns);
        int cardHeight = scrolls ? Math.max(dp(MIN_CARD_HEIGHT), cell(side.height, 2)) : cell(side.height, rows);
        gridHeight = scrolls ? rows * (cardHeight + gap) - gap : side.height;
        place(bestColumns, rows, cardHeight);
    }

    /**
     * Looks for the best division between the large card and the grid.
     *
     * @return the columns of the grid and its size beside or below the large card, or null when nothing fits
     */
    private int[] fit(int along, int count, boolean hasLarge, int leastWidth, int leastHeight, int leastLarge) {
        int[] found = null;
        double best = Double.MAX_VALUE;
        double ideal = landscape ? 0.44 : 0.54;
        for (int columns = 1; columns <= Math.min(4, count); columns++) {
            int rows = rows(count, columns);
            for (int percent = hasLarge ? 28 : 100; percent <= (hasLarge ? 66 : 100); percent += 2) {
                int size = hasLarge ? (along - gap) * percent / 100 : along;
                if (hasLarge && along - gap - size < leastLarge) continue;
                int cardWidth = cell(landscape && hasLarge ? size : content.width, columns);
                int cardHeight = cell(!landscape && hasLarge ? size : content.height, rows);
                if (cardWidth < leastWidth || cardHeight < leastHeight) continue;
                double score = Math.abs(Math.log((double) cardWidth / cardHeight / CARD_SHAPE))
                        + (hasLarge ? 2 * Math.abs(percent / 100.0 - ideal) : 0)
                        + 0.15 * (columns * rows - count);
                if (score < best) {
                    best = score;
                    found = new int[]{columns, size};
                }
            }
        }
        return found;
    }

    /** The first card also takes the places that would stay empty in the first row. */
    private void place(int columns, int rows, int cardHeight) {
        int cardWidth = cell(side.width, columns);
        int spare = columns * rows - small.length;
        int at = 0;
        for (int i = 0; i < small.length; i++) {
            int span = i == 0 ? 1 + spare : 1;
            int column = at % columns;
            int row = at / columns;
            int left = column * (cardWidth + gap);
            int right = column + span == columns ? side.width : left + span * (cardWidth + gap) - gap;
            small[i] = new Box(left, row * (cardHeight + gap), right - left, cardHeight);
            at += span;
        }
    }

    boolean scrolls() {
        return side != null && gridHeight > side.height;
    }

    /** Whether any part of a small card can be seen when the grid is scrolled down by scrollY. */
    boolean onScreen(int index, int scrollY) {
        Box b = small[index];
        return b.bottom() > scrollY && b.top < scrollY + side.height;
    }

    private static int rows(int count, int columns) {
        return (count + columns - 1) / columns;
    }

    private int cell(int size, int count) {
        return (size - gap * (count - 1)) / count;
    }

    private int dp(int value) {
        return Math.round(value * density);
    }
}
