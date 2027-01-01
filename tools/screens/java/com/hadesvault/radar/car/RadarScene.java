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
        CarPainter painter = new CarPainter(c, true);
        painter.theme(theme);
        CarState state = state(name);
        return (v, canvas) -> draw(canvas, v.getWidth(), v.getHeight(), painter, state);
    }

    /** One street alone, into the whole canvas. */
    public static void draw(Canvas canvas, Context c, int w, int h, String name, String theme) throws Exception {
        CarPainter painter = new CarPainter(c, true);
        painter.theme(theme);
        draw(canvas, w, h, painter, state(name));
    }

    private static CarState state(String name) throws Exception {
        CarState state = Examples.all(new PictureWords(new File(System.getProperty("words")))).get(name);
        if (state == null) throw new IllegalArgumentException(name);
        return state;
    }

    private static void draw(Canvas canvas, int w, int h, CarPainter painter, CarState state) {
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
    }

    /** The traffic of {@link Loop} at one moment after the other, so that the painter moves everything as it does on the player. */
    public static final class Moving implements BiConsumer<View, Canvas> {
        /** Radar draws so often while something moves. */
        private static final double STEP = .04;
        /** So long before its first picture it has been running. */
        private static final double BEFORE = 3;
        private final Loop loop;
        private final CarPainter painter;
        private Bitmap aside;
        private double time;
        private double wanted;

        private Moving(Context c, String theme, double from) throws Exception {
            loop = new Loop(new PictureWords(new File(System.getProperty("words"))));
            painter = new CarPainter(c, true);
            painter.theme(theme);
            time = from - BEFORE;
            wanted = from;
        }

        public Loop loop() {
            return loop;
        }

        /** Only forward. @param seconds of the loop; it can go on into the next round */
        public void to(double seconds) {
            wanted = seconds;
        }

        @Override
        public void accept(View v, Canvas canvas) {
            draw(canvas, v.getWidth(), v.getHeight());
        }

        public void draw(Canvas canvas, int w, int h) {
            if (w <= 0 || h <= 0) return;
            if (aside == null || aside.getWidth() != w || aside.getHeight() != h) aside = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            while (time + STEP < wanted) step(aside, w, h, time + STEP);
            step(aside, w, h, wanted);
            canvas.drawBitmap(aside, 0, 0, null);
        }

        private void step(Bitmap on, int w, int h, double to) {
            time = to;
            long now = Examples.NOW + Math.round(to * 1000);
            CarState state = loop.state(to, now);
            painter.draw(new Canvas(on), w, h, state, now);
            // The figures are made on a thread of their own, and until then plain forms stand in their places. A figure can be ready before
            // the drawing that ordered it ends, so nothing waits any more but its plain form is in the picture: always draw once again.
            do {
                try {
                    while (painter.waits()) Thread.sleep(2);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                painter.draw(new Canvas(on), w, h, state, now);
            } while (painter.waits());
        }
    }

    /** @param from second of the loop at which the first picture is taken */
    public static Moving moving(Context c, String theme, double from) throws Exception {
        return new Moving(c, theme, from);
    }
}
