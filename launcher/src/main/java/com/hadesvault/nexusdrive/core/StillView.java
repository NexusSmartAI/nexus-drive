/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.annotation.SuppressLint;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.view.View;

/**
 * Behind everything of one screen: the ground with all tiles, shadows and drawings that never move, as one opaque picture. It
 * is drawn in the background, once for each size, theme and content; until then there is a plain colour. The graphics chip
 * then paints one picture instead of many layers. It holds width x height x 4 bytes, 3,686,400 at 1280x720, and while a new
 * one is made the same again. Main thread only.
 */
@SuppressLint("ViewConstructor")
public final class StillView extends View {
    private static final Still EMPTY = (m, w, h) -> { };

    private final Exec exec;
    /** Only tiles, no ground: for a part that scrolls over the ground. */
    private final boolean clear;
    private Palette palette;
    private Still still = EMPTY;
    private Bitmap picture;
    /** What picture shows: its theme. */
    private Palette shown;
    private Cancel job = Cancel.NONE;
    /** Goes up with each order, so that a late answer to an older one is not taken. */
    private int order;
    /** The part that the waiting order draws again; null for all. */
    private Rect part;
    private boolean waiting;
    /** The picture was given back by trim(), so the next drawing asks for it again. */
    private boolean trimmed;

    public StillView(Context c, Exec exec, Palette p) {
        this(c, exec, p, false);
    }

    /** @param clear true for a picture without the ground, for the inside of something that scrolls */
    public StillView(Context c, Exec exec, Palette p, boolean clear) {
        super(c);
        this.exec = exec;
        this.clear = clear;
        palette = p;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void palette(Palette p) {
        if (p == palette) return;
        palette = p;
        // Never the picture of another theme behind the new colours, and never two themes in memory.
        picture = null;
        invalidate();
        bake(null);
    }

    /** What stands on the ground. The old picture stays until the new one is ready. */
    public void still(Still s) {
        still = s;
        bake(null);
    }

    /** The same, when only this part of the screen has changed: much quicker. */
    public void still(Still s, Rect changed) {
        still = s;
        bake(changed);
    }

    /** The picture is ready and belongs to the present theme. */
    public boolean ready() {
        return picture != null;
    }

    /** Lets go of the picture while nobody sees it. It is made again when the view is drawn the next time. */
    public void trim(int level) {
        if (level < ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) return;
        job.cancel();
        order++;
        waiting = false;
        picture = null;
        trimmed = true;
        invalidate();
    }

    @Override
    public boolean isOpaque() {
        return !clear;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        bake(null);
    }

    private void bake(Rect changed) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        job.cancel();
        Bitmap old = picture != null && shown == palette && picture.getWidth() == w && picture.getHeight() == h ? picture : null;
        if (changed == null || old == null) {
            part = null;
        } else if (!waiting) {
            part = new Rect(changed);
        } else if (part != null) {
            // The order before was not carried out, so its part is still to be done.
            part.union(changed);
        }
        waiting = true;
        trimmed = false;
        int number = ++order;
        Palette p = palette;
        Still what = still;
        Rect where = part == null ? null : new Rect(part);
        float dp = getResources().getDisplayMetrics().density;
        job = exec.load(() -> draw(where == null ? null : old, where, what, p, dp, w, h, clear), b -> take(b, number, p),
                // Lack of memory, or nothing could be drawn: the plain colour stays, and the next change tries again.
                e -> waiting = false);
    }

    /** Any thread. @param old  the picture that is changed in one part only, or null */
    static Bitmap draw(Bitmap old, Rect where, Still what, Palette p, float dp, int w, int h, boolean clear) {
        Bitmap b = old == null ? Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) : old.copy(Bitmap.Config.ARGB_8888, true);
        Canvas c = new Canvas(b);
        if (old != null) c.clipRect(where);
        Material m = new Material(c, p, dp, w, h);
        if (!clear) m.ground();
        else if (old != null) c.drawColor(0, PorterDuff.Mode.CLEAR);
        what.draw(m, w, h);
        b.setHasAlpha(clear);
        return b;
    }

    private void take(Bitmap b, int number, Palette p) {
        if (number != order) return;
        waiting = false;
        picture = b;
        shown = p;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (picture != null && picture.getWidth() == getWidth() && picture.getHeight() == getHeight()) {
            canvas.drawBitmap(picture, 0, 0, null);
            return;
        }
        if (!clear) canvas.drawColor(palette.background);
        if (trimmed) bake(null);
    }
}
