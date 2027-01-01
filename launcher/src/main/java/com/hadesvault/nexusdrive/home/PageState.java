/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import java.util.Collections;
import java.util.List;

/** Which of some pages is the present one, whether it moves, and when a touch becomes a swipe. Free of Android types. */
final class PageState {
    private List<String> ids = Collections.emptyList();
    /** What to look for when the pages change: the present page, also while there are none because they stand beside each other. */
    private String wish = "";
    private int current;
    private boolean sliding;
    private float downX;
    private float downY;
    /** The present touch cannot become a swipe any more: it was one already, or there are two fingers. */
    private boolean decided = true;

    /** The present page stays when it is still there. @param now widget IDs */
    void set(List<String> now) {
        ids = now;
        sliding = false;
        current = Math.max(0, find(wish));
        if (!now.isEmpty()) wish = id();
    }

    int count() {
        return ids.size();
    }

    int current() {
        return current;
    }

    /** The one that a swipe or a tap on the dots brings. */
    int next() {
        return ids.isEmpty() ? 0 : (current + 1) % ids.size();
    }

    /** The widget ID of the present page, "" without one. */
    String id() {
        return current < ids.size() ? ids.get(current) : "";
    }

    /** Whether this page is seen and does not move. */
    boolean rests(int page) {
        return !sliding && page == current && page < ids.size();
    }

    private int find(String words) {
        int found = -1;
        for (String id : words.split(" ")) found = Math.max(found, ids.indexOf(id));
        return found;
    }

    /**
     * At once, without a slide.
     *
     * @param words widget IDs with spaces between them; none of these pages: the first
     * @return false when that is the present page and it rests
     */
    boolean page(String words) {
        int wanted = Math.max(0, find(words));
        boolean other = wanted != current || sliding;
        current = wanted;
        sliding = false;
        wish = ids.isEmpty() ? words : id();
        return other;
    }

    /** With a slide, which may begin before the last one has ended. @return false when nothing is to move */
    boolean turn(int to) {
        if (to < 0 || to >= ids.size() || to == current) return false;
        current = to;
        wish = id();
        sliding = true;
        return true;
    }

    void arrived() {
        sliding = false;
    }

    void down(float x, float y) {
        downX = x;
        downY = y;
        decided = ids.size() < 2;
    }

    void secondFinger() {
        decided = true;
    }

    /** @return once for each touch, when it becomes a swipe: -1 to the left, 1 to the right; else 0 */
    int moved(float x, float y, float least) {
        int direction = decided ? 0 : Swipe.direction(x - downX, y - downY, least);
        if (direction != 0) decided = true;
        return direction;
    }
}
