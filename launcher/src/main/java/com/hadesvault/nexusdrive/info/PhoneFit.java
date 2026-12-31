/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * Where everything goes in the card of the phone app, in dp: the drawing, below it a hairline, the buttons for the music when
 * there is some, and two lines of words. Free of Android types.
 */
final class PhoneFit {
    /** Three keys side by side with their gaps need this. */
    static final int THREE_KEYS = 3 * 64 + 2 * 8;
    static final int KEY = 64;
    private static final int KEYS = 76;
    /** From the hairline to the lower edge, in a high card and in a low one. */
    private static final int FOOT = 96;
    private static final int LOW_FOOT = 72;
    private static final int HIGH_CARD = 380;
    /** Below this the drawing would be a blot: only the words are left, in the middle. */
    private static final int LEAST_ART = 64;
    private static final float MOST_SCALE = 1.1f;

    /** Middle of the drawing. */
    final float artX;
    final float artY;
    /** Size of the drawing; 0 for none. */
    final float scale;
    /** 0 for none. */
    final int line;
    /** Upper edge of the keys; 0 for none. */
    final int keys;
    /** Else only play and next. */
    final boolean previous;
    /** The words stand on these. */
    final int first;
    final int second;

    /** @param music the app plays something, or has something to play */
    PhoneFit(int width, int height, boolean music) {
        int foot = height >= HIGH_CARD ? FOOT : LOW_FOOT;
        boolean buttons = music && height >= foot + KEYS;
        int room = height - foot - (buttons ? KEYS : 0);
        artX = width / 2f;
        previous = width >= THREE_KEYS + 16;
        if (room < LEAST_ART) {
            // The words, with the keys above them when they fit.
            int top = (height - (buttons ? KEYS : 0) - 48) / 2;
            scale = 0;
            artY = 0;
            line = 0;
            keys = buttons ? Math.max(4, top) : 0;
            first = top + (buttons ? KEYS : 0) + 20;
        } else {
            line = room;
            artY = room / 2f + 2;
            scale = Math.min(MOST_SCALE, Math.min((width - 24) / 2f / PhoneArt.HALF_WIDTH,
                    (room / 2f - (room > 200 ? 20 : 8)) / PhoneArt.HALF_HEIGHT));
            keys = buttons ? line + 10 : 0;
            // From the hairline, or from the keys, to the first line of words.
            first = height - foot + (foot == FOOT ? 42 : 31);
        }
        second = first + (foot == FOOT ? 28 : 25);
    }
}
