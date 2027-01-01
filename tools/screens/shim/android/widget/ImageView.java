/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;

public class ImageView extends View {
    public enum ScaleType { MATRIX, FIT_XY, FIT_START, FIT_CENTER, FIT_END, CENTER, CENTER_CROP, CENTER_INSIDE }

    private Drawable d;
    private ScaleType type = ScaleType.FIT_CENTER;
    private ColorStateList tint;
    private ColorFilter filter;
    private int alpha = 255;

    public ImageView(Context c) {
        super(c);
    }

    public ImageView(Context c, AttributeSet a) {
        super(c);
    }

    public void setImageResource(int id) {
        setImageDrawable(id == 0 ? null : getContext().getDrawable(id));
    }

    public void setImageDrawable(Drawable d) {
        this.d = d;
        apply();
        requestLayout();
    }

    public void setImageBitmap(Bitmap b) {
        setImageDrawable(b == null ? null : new BitmapDrawable(getResources(), b));
    }

    public Drawable getDrawable() {
        return d;
    }

    public void setScaleType(ScaleType t) {
        type = t;
    }

    public void setImageTintList(ColorStateList c) {
        tint = c;
        apply();
    }

    public ColorStateList getImageTintList() {
        return tint;
    }

    public void setColorFilter(ColorFilter f) {
        filter = f;
        apply();
    }

    public final void setColorFilter(int c) {
        setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_ATOP));
    }

    public void setImageAlpha(int a) {
        alpha = a;
        apply();
    }

    private void apply() {
        if (d == null) return;
        d.setAlpha(alpha);
        if (filter != null) d.setColorFilter(filter);
        else if (tint != null) d.setTintList(tint);
        else d.setColorFilter(null);
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int w = d == null ? 0 : Math.max(0, d.getIntrinsicWidth());
        int h = d == null ? 0 : Math.max(0, d.getIntrinsicHeight());
        setMeasuredDimension(resolveSize(Math.max(w + getPaddingLeft() + getPaddingRight(), getSuggestedMinimumWidth()), ws),
                resolveSize(Math.max(h + getPaddingTop() + getPaddingBottom(), getSuggestedMinimumHeight()), hs));
    }

    @Override
    protected void onDraw(Canvas c) {
        if (d == null) return;
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float dw = d.getIntrinsicWidth();
        float dh = d.getIntrinsicHeight();
        if (w <= 0 || h <= 0) return;
        c.save();
        c.translate(getPaddingLeft(), getPaddingTop());
        c.clipRect(0, 0, w, h);
        if (dw <= 0 || dh <= 0 || type == ScaleType.FIT_XY) {
            d.setBounds(0, 0, Math.round(w), Math.round(h));
        } else {
            float k = type == ScaleType.CENTER ? 1 : type == ScaleType.CENTER_CROP ? Math.max(w / dw, h / dh) : Math.min(w / dw, h / dh);
            if (type == ScaleType.CENTER_INSIDE) k = Math.min(1, k);
            c.translate((w - dw * k) / 2, (h - dh * k) / 2);
            c.scale(k, k);
            d.setBounds(0, 0, Math.round(dw), Math.round(dh));
        }
        d.draw(c);
        c.restore();
    }
}
