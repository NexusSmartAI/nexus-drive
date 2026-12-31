/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.CarArt;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StillView;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * What stands in the card while Radar shows nothing: one short sentence and perhaps one key, over a grey car with cameras that
 * are off. The car is only a hint of what the place is for. It is so dim that the words are easy to read, and nothing of it is
 * lit, so that it cannot be taken for a Radar that watches.
 */
@SuppressLint("ViewConstructor")
final class RadarCover extends ViewGroup {
    /** How much of the car is taken away; see RadarCoverTest. */
    static final float DIM = 0.64f;
    private static final int KEY_WIDTH = 300;
    private static final int KEY_HEIGHT = 66;
    /** From the lower edge to the line under the sentence, in dp. */
    private static final int LOW = 20;
    /** In a lower card there is only the common message. */
    private static final int LEAST_HEIGHT = 150;

    private final StillView car;
    private final TextView words;
    private final TextView key;
    private final View message;

    /**
     * @param withCar false where the empty field behind the screen may be seen instead; true covers all that lies below
     * @param button  null for none
     */
    RadarCover(Context c, Palette p, boolean withCar, CharSequence sentence, CharSequence button, Runnable onTap) {
        super(c);
        car = withCar ? new StillView(c, Core.get(c).exec(), p) : null;
        if (withCar) {
            setBackgroundColor(p.screen1);
            car.still(RadarCover::draw);
            addView(car);
        }
        words = Ui.text(c, p.text, 19);
        words.setText(sentence);
        words.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.setGravity(Gravity.CENTER);
        words.setMaxLines(2);
        addView(words);
        key = button == null ? null : Ui.button(c, p, button, true, onTap);
        if (key != null) {
            key.setTextSize(21);
            addView(key);
        }
        message = Ui.message(c, p, p.text, sentence, button, onTap);
        addView(message);
    }

    private static void draw(Material m, int w, int h) {
        Palette p = m.p;
        m.rect(0, 0, w, h, 0, Material.down(0, h, p.screen0, p.screen1));
        float k = Math.min(m.dp, h / 392f);
        float x = w / 2f;
        float y = 0.42f * h;
        Path lanes = new Path();
        for (float top = 8 * k; top < h; top += 40 * k) {
            for (int side = -1; side <= 1; side += 2) {
                lanes.moveTo(x + side * 56 * k, top);
                lanes.lineTo(x + side * 56 * k, top + 22 * k);
            }
        }
        m.line(lanes, 3 * k, Palette.part(p.text, 0.3f));
        CarArt.other(m, x, y, 0.62f * k, 0);
        for (int i = 0; i < 4; i++) {
            float cx = x + (i == 2 ? 30 : i == 3 ? -30 : 0) * k;
            float cy = y + (i == 0 ? -68 : i == 1 ? 68 : -6) * k;
            m.circle(cx, cy, 3.8f * k, p.screen0);
            m.ring(cx, cy, 3.8f * k, 2.2f * k, p.edge);
        }
        m.rect(0, 0, w, h, 0, Palette.part(Palette.mix(p.screen0, p.screen1, 0.5f), DIM));
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        int wide = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY);
        int high = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY);
        if (car != null) car.measure(wide, high);
        boolean low = h < dp(LEAST_HEIGHT);
        ArtTile.see(message, low);
        ArtTile.see(words, !low);
        if (key != null) ArtTile.see(key, !low);
        if (low) {
            message.measure(wide, high);
            return;
        }
        words.measure(MeasureSpec.makeMeasureSpec(w - dp(24), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        if (key != null) key.measure(MeasureSpec.makeMeasureSpec(Math.min(dp(KEY_WIDTH), w - dp(24)), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(KEY_HEIGHT), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        int h = b - t;
        if (car != null) car.layout(0, 0, w, h);
        if (message.getVisibility() == VISIBLE) {
            message.layout(0, 0, w, h);
            return;
        }
        int bottom = h - dp(LOW) + dp(6);
        int top = bottom - words.getMeasuredHeight();
        int x = (w - words.getMeasuredWidth()) / 2;
        words.layout(x, top, x + words.getMeasuredWidth(), bottom);
        if (key == null) return;
        x = (w - key.getMeasuredWidth()) / 2;
        key.layout(x, top - dp(14) - key.getMeasuredHeight(), x + key.getMeasuredWidth(), top - dp(14));
    }

    private int dp(float dp) {
        return Ui.dp(getContext(), dp);
    }
}
