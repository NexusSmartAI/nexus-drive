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

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** Makes the tiles that have nothing to do with a warning a little darker while it lasts. It takes no touch. */
@SuppressLint("ViewConstructor")
final class Veil extends View {
    private static final int STRENGTH = 64;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float radius;
    /** Null for a tile that is not there. */
    private HomePlan.Box[] tiles = {};
    private int above;

    Veil(Context c, Palette p) {
        super(c);
        radius = Ui.dp(c, Ui.RADIUS);
        palette(p);
        setVisibility(GONE);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void palette(Palette p) {
        paint.setColor(Palette.alpha(p.screen1, STRENGTH));
        invalidate();
    }

    /** @param above from the upper end of this view to the cards */
    void over(int above, HomePlan.Box... tiles) {
        this.above = above;
        this.tiles = tiles;
        invalidate();
    }

    void on(boolean on) {
        int wanted = on ? VISIBLE : GONE;
        if (getVisibility() != wanted) setVisibility(wanted);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (HomePlan.Box b : tiles) {
            if (b != null) canvas.drawRoundRect(b.left, b.top + above, b.right(), b.bottom() + above, radius, radius, paint);
        }
    }
}
