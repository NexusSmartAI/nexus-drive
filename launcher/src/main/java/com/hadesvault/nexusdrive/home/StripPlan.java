/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.home.HomePlan.Box;
import com.hadesvault.nexusdrive.home.HomePlan.Place;

/**
 * Where clock, date and signs stand in the top bar, in pixels from its left end. The ring of the speed may reach into the bar:
 * the clock stands before it and the date behind it. Free of Android types.
 */
final class StripPlan {
    /** Between the ring and the date, or the edge of the car data and the date, in dp. */
    private static final int BEFORE_DATE = 16;

    final int clock;
    /** -1: right after the clock. */
    final int date;
    /** Where the last sign ends. */
    final int end;

    StripPlan(HomePlan p, float density) {
        Box car = p.box(Place.OBD);
        Box ring = p.box(Place.SPEED);
        boolean beside = p.landscape && !p.scrolls() && ring != null;
        boolean apart = beside && car != null;
        int from = apart ? p.front.left : 0;
        int to = apart && car.left < from ? car.right() : p.content.width;
        clock = from + Math.round(2 * density);
        end = to - Math.round(density);
        int before = Math.round(BEFORE_DATE * density);
        // The card is wider than the ring, which is as wide as the card is high.
        date = apart ? car.left + before : beside && ring.top < 0 ? ring.left + ring.height + before : -1;
    }
}
