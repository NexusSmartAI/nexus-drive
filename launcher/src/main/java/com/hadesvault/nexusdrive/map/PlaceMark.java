/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Exec;
import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;

/**
 * The own place on the map: a round key with an arrow in the direction of travel, or with a dot while that is unknown. When
 * the position is old, the key lies flat and the sign is grey. It has no colour, because blue belongs to what Radar sees. The
 * key is a small picture made in the background, with the shadow always below it; only the arrow turns. Each picture has
 * 112 x 112 dp, so 50 KB at 1280x720.
 */
final class PlaceMark {
    /** Half of the picture, in dp. */
    static final int HALF = 56;

    private final Exec exec;
    private final float dp;
    private final Runnable ready;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow;
    private Bitmap fresh;
    private Bitmap old;
    /** Of the sign while the position is old. */
    private int quiet = 0xFFFFFFFF;
    private Cancel job = Cancel.NONE;

    /** @param ready after the pictures are there */
    PlaceMark(Context c, Exec exec, Runnable ready) {
        this.exec = exec;
        this.ready = ready;
        dp = c.getResources().getDisplayMetrics().density;
        arrow = Shapes.path("M0-15L11.5 12L0 6.5L-11.5 12z");
        android.graphics.Matrix larger = new android.graphics.Matrix();
        larger.setScale(dp, dp);
        arrow.transform(larger);
        paint.setColor(0xFFFFFFFF);
        paint.setStrokeWidth(2 * dp);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    void theme(Palette p) {
        job.cancel();
        fresh = null;
        old = null;
        quiet = p.textDim;
        float scale = dp;
        job = exec.load(() -> new Bitmap[]{draw(p, scale, true), draw(p, scale, false)}, both -> {
            fresh = both[0];
            old = both[1];
            ready.run();
        }, e -> {
            // Lack of memory: the arrow alone still says where the car is.
        });
    }

    private static Bitmap draw(Palette p, float dp, boolean fresh) {
        int size = Math.round(2 * HALF * dp);
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Material m = new Material(new Canvas(b), p, dp, size, size);
        float c = size / 2f;
        float r = 30 * dp;
        if (!fresh) {
            m.circle(c, c, r, p.ring1);
            return b;
        }
        m.shadow(c - r, c - r, 2 * r, 2 * r, r, 7, 7, 0.55f);
        m.circle(c, c, r, Material.down(c - r, c + r, p.ring0, p.ring1));
        m.ring(c, c, r - 0.6f * dp, 1.2f * dp, Material.down(c - r, c + r, 0x66FFFFFF, 0x14FFFFFF));
        return b;
    }

    /** At the present origin of the canvas. @param turn  of the arrow, in degrees; NaN for a dot */
    void draw(Canvas canvas, float turn, boolean stale) {
        Bitmap b = stale ? old : fresh;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(stale ? quiet : 0xFFFFFFFF);
        if (b != null) canvas.drawBitmap(b, -b.getWidth() / 2f, -b.getHeight() / 2f, null);
        if (Float.isNaN(turn)) {
            canvas.drawCircle(0, 0, 9 * dp, paint);
            return;
        }
        canvas.save();
        canvas.rotate(turn);
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        canvas.drawPath(arrow, paint);
        canvas.restore();
    }
}
