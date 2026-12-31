/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/** Where everything goes in the card of the 360 app, in dp: the ring, a hairline and the words. Free of Android types. */
final class CameraFit {
    private static final int FOOT = 96;
    private static final int LOW_FOOT = 72;
    private static final int HIGH_CARD = 380;
    /** Below this the ring would be a blot. */
    private static final int LEAST_ART = 80;

    /** Of the ring; 0 for none. */
    final float radius;
    /** Middle of the ring. */
    final float artY;
    /** 0 for none. */
    final int line;
    /** The large word stands on this. */
    final int word;
    /** First line of the small words below it. */
    final int note;

    /** @param note there is something to say below the word, in one or two lines */
    CameraFit(int width, int height, boolean note) {
        boolean high = height >= HIGH_CARD;
        int foot = high ? FOOT : LOW_FOOT;
        int room = height - foot;
        if (room < LEAST_ART) {
            radius = 0;
            artY = 0;
            line = 0;
            word = height / 2 + (note ? -12 : 10);
        } else {
            line = room;
            artY = room / 2f + 2;
            radius = Math.min(0.45f * width, room / 2f - (high ? 20 : 10));
            word = room + (high ? note ? 34 : 59 : note ? 30 : 46);
        }
        this.note = word + (high ? 26 : 23);
    }
}
