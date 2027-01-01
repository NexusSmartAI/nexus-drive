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
    /** After a lack of memory, until it is tried once more. */
    private static final long AGAIN_MS = 5000;

    private final Exec exec;
    /** Only tiles, no ground: for a part that scrolls over the ground. */
    private final boolean clear;
    private Palette palette;
    private Still still = EMPTY;
    private Bitmap picture;
    /** What picture shows: its theme. */
    private Palette shown;
    private Cancel job = Cancel.NONE;
    private Cancel again = Cancel.NONE;
    private final BakeOrder order = new BakeOrder();
    private boolean closed;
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
        drop();
        trimmed = true;
        invalidate();
    }

    /** For a view that is hidden itself and must have its picture before it is drawn the next time. */
    public void wake() {
        if (trimmed) bake(null);
    }

    /** The screen has ended: no picture is made for it any more. */
    void close() {
        closed = true;
        drop();
    }

    private void drop() {
        job.cancel();
        again.cancel();
        order.drop();
        picture = null;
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
        if (closed || w <= 0 || h <= 0) {
            // Without room nobody can see it, so it must not hold memory either.
            drop();
            return;
        }
        job.cancel();
        again.cancel();
        Bitmap old = picture != null && shown == palette && picture.getWidth() == w && picture.getHeight() == h ? picture : null;
        int number = changed == null ? order.all()
                : order.part(old != null, changed.left, changed.top, changed.right, changed.bottom);
        trimmed = false;
        Palette p = palette;
        Still what = still;
        Rect where = order.whole() ? null : new Rect(order.left, order.top, order.right, order.bottom);
        float dp = getResources().getDisplayMetrics().density;
        job = exec.load(() -> draw(where == null ? null : old, where, what, p, dp, w, h, clear), b -> take(b, number, p),
                e -> failed(number));
    }

    /** Lack of memory, or too much other work: what was there stays, also the plain colour. */
    private void failed(int number) {
        if (order.isNewest(number) && order.failed()) again = exec.later(AGAIN_MS, () -> bake(null));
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
        if (!order.isNewest(number)) return;
        order.done();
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
