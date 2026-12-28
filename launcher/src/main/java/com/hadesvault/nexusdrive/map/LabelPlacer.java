/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.Arrays;

/** Decides which names are shown, so that they do not cover each other. Allocates nothing. */
final class LabelPlacer {
    static final int MAX = 40;

    private final float[] boxes = new float[MAX * 4];
    private final String[] texts = new String[MAX];
    private int count;

    void begin() {
        Arrays.fill(texts, 0, count, null);
        count = 0;
    }

    /** @return true when there is room; the place is then taken. The same text is accepted only once. */
    boolean place(String text, float left, float top, float right, float bottom) {
        if (count == MAX) return false;
        for (int i = 0; i < count; i++) {
            int b = i * 4;
            if (left < boxes[b + 2] && right > boxes[b] && top < boxes[b + 3] && bottom > boxes[b + 1]) return false;
            if (texts[i].equals(text)) return false;
        }
        int b = count * 4;
        boxes[b] = left;
        boxes[b + 1] = top;
        boxes[b + 2] = right;
        boxes[b + 3] = bottom;
        texts[count++] = text;
        return true;
    }
}
