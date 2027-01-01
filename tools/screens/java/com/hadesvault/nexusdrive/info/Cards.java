/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Views;

import java.util.function.Consumer;

import com.hadesvault.nexusdrive.core.Still;

/** Cards in states that a PC cannot bring about by itself, each on a tile of its size on 1280x720. */
public final class Cards {
    private Cards() {
    }

    /** All states of the phone card, the camera card and the cover of Radar side by side; 1200x1530. */
    public static View all(Context c, Palette p) {
        Sheet s = new Sheet(c, p);
        s.phone(12, 12, 256, 487).words("CarPlay", "Android Auto", "");
        s.phone(280, 12, 256, 487).music("A song with a long name that has no room", "Artist", "", true);
        s.phone(548, 12, 256, 487).words("Choose app", "", "");
        s.phone(816, 12, 174, 302).words("CarPlay", "Android Auto", "");
        s.phone(1002, 12, 174, 302).music("Song", "Artist", "", false);
        s.phone(816, 326, 200, 150).words("CarPlay", "Android Auto", "");
        s.camera(12, 511, 364, 487, true).show("360°", true, "", "");
        s.camera(388, 511, 364, 487, false).show("360°", true, "A camera is in use", "");
        s.camera(764, 511, 223, 394, false).show("Front camera app", false, "", "");
        s.camera(999, 511, 174, 302, false).show("360°", true, "Window is off", "");
        s.camera(999, 825, 174, 120, false).show("Choose app", false, "", "");
        s.radar(12, 1010, 520, 392, "Radar is not watching", "Start Radar");
        s.radar(544, 1010, 336, 208, "Radar is not watching", "Start Radar");
        s.radar(892, 1010, 280, 140, "Radar is not set up", "Set up Radar");
        s.radar(544, 1230, 336, 208, "Connecting to Radar", null);
        return s;
    }

    private static final class Sheet extends ViewGroup {
        private final Palette p;
        private final StillView back;
        private Still tiles = (m, w, h) -> { };

        Sheet(Context c, Palette p) {
            super(c);
            this.p = p;
            back = new StillView(c, Core.get(c).exec(), p);
            put(back, 0, 0, 1200, 1530);
        }

        PhoneCard phone(int x, int y, int w, int h) {
            PhoneCard v = new PhoneCard(getContext(), p, art(x, y, w, h), () -> { }, new PhoneCard.Buttons() {
                @Override
                public void previous() {
                }

                @Override
                public void toggle() {
                }

                @Override
                public void next() {
                }
            });
            put(v, x, y, w, h);
            return v;
        }

        CameraCard camera(int x, int y, int w, int h, boolean moves) {
            CameraCard v = new CameraCard(getContext(), p, () -> moves, art(x, y, w, h), () -> { });
            v.views(Views.of(3, 3, 3, 3));
            put(v, x, y, w, h);
            return v;
        }

        void radar(int x, int y, int w, int h, String sentence, String button) {
            put(new RadarCover(getContext(), p, true, sentence, button, () -> { }), x, y, w, h);
        }

        private Consumer<Still> art(int x, int y, int w, int h) {
            return s -> {
                Still before = tiles;
                tiles = (m, a, b) -> {
                    before.draw(m, a, b);
                    m.tile(x, y, w, h, 20 * m.dp);
                    m.canvas.save();
                    m.canvas.translate(x, y);
                    s.draw(m, w, h);
                    m.canvas.restore();
                };
                back.still(tiles);
            };
        }

        private void put(View v, int x, int y, int w, int h) {
            v.setTag(new int[]{x, y, w, h});
            addView(v);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            for (int i = 0; i < getChildCount(); i++) {
                int[] a = (int[]) getChildAt(i).getTag();
                getChildAt(i).measure(MeasureSpec.makeMeasureSpec(a[2], MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(a[3], MeasureSpec.EXACTLY));
            }
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            for (int i = 0; i < getChildCount(); i++) {
                int[] a = (int[]) getChildAt(i).getTag();
                getChildAt(i).layout(a[0], a[1], a[0] + a[2], a[1] + a[3]);
            }
        }
    }
}
