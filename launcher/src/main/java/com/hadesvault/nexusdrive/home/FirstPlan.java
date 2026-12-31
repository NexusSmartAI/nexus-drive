/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.home.HomePlan.Box;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the tiles stand on the first page of the settings. Two rows when the screen has room for them, else three columns that
 * scroll. Free of Android types; all measures in pixels, except where dp is said.
 */
final class FirstPlan {
    /** Upper edge of the tiles, in dp. */
    static final int TOP = 78;
    static final int GAP = 12;
    static final int MORE = 73;
    /** Height of a tile when the page scrolls, and what is too little for two rows. */
    static final int LOW = 206;
    private static final int LEAST_WIDTH = 230;
    private static final int LEAST_HEIGHT = 200;
    /** The theme and the three keys behind it, which are always there. */
    private static final int OWN = 4;

    /** In this order: tiles of the sections, sound, theme, internet, my apps, player settings. */
    final List<Box> tiles = new ArrayList<>();
    Box more;
    /** The left half of the last line while the set-up is open, else null. */
    Box finish;
    /** Below the last line, with the margin. */
    int height;
    boolean scrolls;

    private final float dp;
    private final int width;

    private FirstPlan(int width, float dp) {
        this.width = width;
        this.dp = dp;
    }

    /**
     * @param extra columns of each tile that stands before the theme, 1 or 2; the last of them is the sound of Radar
     * @param setUp whether something of the set-up is still open
     */
    static FirstPlan of(int width, int height, float dp, int[] extra, boolean setUp) {
        FirstPlan p = new FirstPlan(width, dp);
        int before = 0;
        for (int columns : extra) before += columns;
        float column = (width / dp - 2 * GAP - 3 * GAP) / 4;
        float row = (height / dp - 188) / 2;
        // Only the sound or nothing: then it shares its row with the theme.
        boolean plain = extra.length <= 1;
        if (column >= LEAST_WIDTH && row >= LEAST_HEIGHT && (plain || before <= 4)) p.rows(extra, before, plain, Math.round(row * dp));
        else p.flow(extra);
        p.last(setUp, height);
        return p;
    }

    private void rows(int[] extra, int before, boolean plain, int high) {
        if (plain) {
            for (int i = 0; i <= extra.length; i++) tiles.add(cell(i, 1, extra.length + 1, 0, high));
            for (int i = 0; i < 3; i++) tiles.add(cell(i, 1, 3, 1, high));
            return;
        }
        int at = 0;
        for (int i = 0; i < extra.length; i++) {
            // The last one takes what is left.
            int columns = i == extra.length - 1 ? 4 - at : extra[i];
            tiles.add(cell(at, columns, 4, 0, high));
            at += columns;
        }
        for (int i = 0; i < 4; i++) tiles.add(cell(i, 1, 4, 1, high));
    }

    /** One after the other in three columns; the theme takes two, because of its three pictures. */
    private void flow(int[] extra) {
        scrolls = true;
        int count = extra.length + OWN;
        int row = 0;
        int at = 0;
        for (int i = 0; i < count; i++) {
            int columns = columns(extra, i);
            if (at + columns > 3) {
                row++;
                at = 0;
            }
            // No hole at the end of a row.
            boolean end = i == count - 1 || at + columns + columns(extra, i + 1) > 3;
            tiles.add(cell(at, end ? 3 - at : columns, 3, row, px(LOW)));
            at += columns;
        }
    }

    private static int columns(int[] extra, int i) {
        return i < extra.length ? extra[i] : i == extra.length ? 2 : 1;
    }

    private void last(boolean setUp, int screen) {
        Box end = tiles.get(tiles.size() - 1);
        int top = end.bottom() + px(GAP);
        int all = width - 2 * px(GAP);
        int half = (all - px(GAP)) / 2;
        if (setUp) finish = new Box(px(GAP), top, half, px(MORE));
        more = setUp ? new Box(px(GAP) + all - half, top, half, px(MORE)) : new Box(px(GAP), top, all, px(MORE));
        height = more.bottom() + px(GAP);
        if (height <= screen) scrolls = false;
    }

    private Box cell(int column, int columns, int of, int row, int high) {
        float gap = GAP * dp;
        float one = (width - gap * (of + 1)) / of;
        int left = Math.round(gap + column * (one + gap));
        int right = Math.round(gap + (column + columns) * (one + gap) - gap);
        return new Box(left, px(TOP) + row * (high + px(GAP)), right - left, high);
    }

    private int px(float value) {
        return Math.round(value * dp);
    }

    /** One tile with a note moves the line of its whole row up, so that all titles of the row stay in line. */
    boolean[] noted(boolean[] note) {
        boolean[] out = new boolean[note.length];
        for (int i = 0; i < note.length; i++) {
            for (int j = 0; j < note.length; j++) out[i] |= note[j] && tiles.get(i).top == tiles.get(j).top;
        }
        return out;
    }
}
