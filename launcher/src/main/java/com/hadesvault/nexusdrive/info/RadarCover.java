/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.radar.ui.CarScene;

/**
 * What stands in the card while Radar shows nothing: a sentence and perhaps a button, over the car of Radar with unlit cameras.
 * The car is only a hint of what the place is for. It is so dim that the words are easy to read, and nothing of it is lit,
 * so that it cannot be taken for a Radar that watches. It has the same colours in all themes, like Radar itself.
 */
@SuppressLint("ViewConstructor")
final class RadarCover extends FrameLayout {
    /** How much of the car is taken away. Words have enough contrast even on white under this; see RadarCoverTest. */
    static final float DIM = 0.82f;
    /** The colours for what lies over the car, whatever the theme of home is. */
    static final Palette OVER = Palette.of(Theme.GRAPHITE);

    /** @param button null for none */
    RadarCover(Context c, CharSequence sentence, CharSequence button, Runnable onTap) {
        super(c);
        setBackgroundColor(CarScene.GROUND);
        CarScene car = new CarScene(c);
        car.setDim(DIM);
        addView(car, full());
        addView(Ui.message(c, OVER, CarScene.TEXT, sentence, button, onTap), full());
    }

    private static LayoutParams full() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }
}
