/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.hadesvault.radar.PictureWords;

import java.io.File;
import java.util.function.BiConsumer;

/** What the process of Radar draws into the surface of the launcher: its real painter with a made-up street. */
public final class RadarScene {
    private RadarScene() {
    }

    /** @param name one of {@link Examples}. @param theme as the launcher tells it to Radar */
    public static BiConsumer<View, Canvas> of(Context c, String name, String theme) throws Exception {
        CarState state = Examples.all(new PictureWords(new File(System.getProperty("words")))).get(name);
        if (state == null) throw new IllegalArgumentException(name);
        CarPainter painter = new CarPainter(c, true);
        painter.theme(theme);
        return (v, canvas) -> {
            int w = v.getWidth();
            int h = v.getHeight();
            if (w <= 0 || h <= 0) return;
            // The figures are made on a thread of their own, and until then plain forms stand in their places.
            Canvas aside = new Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888));
            try {
                painter.draw(aside, w, h, state, Examples.NOW - 2000);
                for (int i = 0; painter.draw(aside, w, h, state, Examples.NOW) || painter.waits(); i++) {
                    if (i > 2000) throw new IllegalStateException("The figures are never ready");
                    Thread.sleep(5);
                }
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            painter.draw(canvas, w, h, state, Examples.NOW);
        };
    }
}
