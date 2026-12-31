/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/** The place of sign, number and credit in the card of the weather, in pixels. Free of Android types. */
final class WeatherPlan {
    /** The size of the card in the drawing. */
    private static final float WIDTH = 170;
    private static final float HEIGHT = 147;

    final float k;
    /** Upper left corner of the drawing: it stands in the middle of a larger card. */
    final float x;
    final float y;

    WeatherPlan(float w, float h) {
        k = Math.min(w / WIDTH, h / HEIGHT);
        x = (w - WIDTH * k) / 2;
        y = (h - HEIGHT * k) / 2;
    }
}
