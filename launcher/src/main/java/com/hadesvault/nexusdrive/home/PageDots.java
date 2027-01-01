/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** One dot for each page, and a longer one for the page that is seen. A tap goes to the next page. */
@SuppressLint("ViewConstructor")
final class PageDots extends View {
    /** The place for the finger, in dp. */
    static final int WIDE = 144;
    private static final int DOT = 10;
    private static final int LONG = 28;
    private static final int GAP = 12;
    /** From the lower edge to the middle of the dots, in dp. */
    private static final int UP = 22;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int count;
    private int current;
    private int color;

    PageDots(Context c, Palette p, Runnable next) {
        super(c);
        palette(p);
        setFocusable(true);
        setOnClickListener(v -> next.run());
    }

    void palette(Palette p) {
        color = p.text;
        setBackground(Ui.touchArea(getContext(), 0, p.text, Ui.KEY_RADIUS));
        invalidate();
    }

    /** @param other title of the page that a tap brings */
    void show(int count, int current, CharSequence other) {
        this.count = count;
        this.current = current;
        setContentDescription(getContext().getString(R.string.home_other_page, other));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density;
        float r = DOT * dp / 2;
        float y = getHeight() - UP * dp;
        float x = (getWidth() - ((count - 1) * (DOT + GAP) + LONG) * dp) / 2;
        for (int i = 0; i < count; i++) {
            float wide = (i == current ? LONG : DOT) * dp;
            paint.setColor(i == current ? color : Palette.part(color, 0.38f));
            canvas.drawRoundRect(x, y - r, x + wide, y + r, r, r, paint);
            x += wide + GAP * dp;
        }
    }
}
