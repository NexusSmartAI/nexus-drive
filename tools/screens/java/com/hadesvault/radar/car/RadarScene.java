/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import com.hadesvault.radar.PictureWords;

import java.io.File;
import java.util.function.BiConsumer;

/** What the process of Radar draws into the surface of the launcher: its real painter with a made-up street. */
public final class RadarScene {
    private RadarScene() {
    }

    /** @param name one of {@link Examples} */
    public static BiConsumer<View, Canvas> of(Context c, String name) throws Exception {
        CarState state = Examples.all(new PictureWords(new File(System.getProperty("words")))).get(name);
        if (state == null) throw new IllegalArgumentException(name);
        CarPainter painter = new CarPainter(c, true);
        return (v, canvas) -> painter.draw(canvas, v.getWidth(), v.getHeight(), state, 0);
    }
}
