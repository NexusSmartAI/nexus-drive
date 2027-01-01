/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.View360;

import screens.Shots;

/** The pictures of the README and of docs/360-WINDOW.md. tools/pictures/make.py puts them there, under these names. */
final class ReadmeShots {
    static void shots(Shots s) {
        s.add("home-dark", () -> HomeShots.evening(Theme.GRAPHITE).picture());
        s.add("home-map", () -> HomeShots.car(Theme.DUSK).picture());
        s.add("home-reversing", () -> HomeShots.evening(Theme.GRAPHITE).radar("reversing").front("4", 4 / 160f, 6)
                .warn(RadarNews.Side.REAR, 3, "Danger: Person, rear").picture());
        s.add("home-360-window", () -> {
            HomeShots.Home home = HomeShots.drive(Theme.TEAL, 2.5);
            FrameLayout.LayoutParams parked = new FrameLayout.LayoutParams(View360.WINDOW_WIDTH, View360.WINDOW_HEIGHT);
            // Where its app leaves it, in pixels: it knows nothing of the tile below.
            parked.leftMargin = 904;
            parked.topMargin = 221;
            ((ViewGroup) home.decor).addView(new Window(home.activity), parked);
            return home.picture();
        });
    }

    /** A plain stand-in for the window of the 360 app: of that only the size is known here. */
    private static final class Window extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Window(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            c.drawColor(0xFF30373B);
            paint.setStrokeWidth(3);
            paint.setColor(0xFF59646A);
            for (int x : new int[]{0, 1}) {
                c.drawLine(x * w, 0, w / 2 + (x - 0.5f) * 0.36f * w, h * 0.27f, paint);
                c.drawLine(x * w, h, w / 2 + (x - 0.5f) * 0.36f * w, h * 0.73f, paint);
            }
            paint.setColor(0xFFC9D2D6);
            c.drawRoundRect(w * 0.36f, h * 0.29f, w * 0.64f, h * 0.71f, 30, 30, paint);
            paint.setColor(0xFF30373B);
            c.drawRoundRect(w * 0.4f, h * 0.38f, w * 0.6f, h * 0.45f, 10, 10, paint);
            c.drawRoundRect(w * 0.41f, h * 0.61f, w * 0.59f, h * 0.65f, 8, 8, paint);
        }
    }
}
