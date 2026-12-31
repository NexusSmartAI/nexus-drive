/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Rect;
import android.view.Gravity;

public class LayerDrawable extends Drawable {
    private static final class Layer {
        Drawable d;
        int l;
        int t;
        int r;
        int b;
        int w = -1;
        int h = -1;
        int gravity;
    }

    private final Layer[] layers;

    public LayerDrawable(Drawable[] all) {
        layers = new Layer[all.length];
        for (int i = 0; i < all.length; i++) {
            layers[i] = new Layer();
            layers[i].d = all[i];
        }
    }

    public void setLayerInset(int i, int l, int t, int r, int b) {
        layers[i].l = l;
        layers[i].t = t;
        layers[i].r = r;
        layers[i].b = b;
    }

    public void setLayerInsetBottom(int i, int b) {
        layers[i].b = b;
    }

    public void setLayerInsetTop(int i, int b) {
        layers[i].t = b;
    }

    public void setLayerSize(int i, int w, int h) {
        layers[i].w = w;
        layers[i].h = h;
    }

    public void setLayerGravity(int i, int g) {
        layers[i].gravity = g;
    }

    public Drawable getDrawable(int i) {
        return layers[i].d;
    }

    public int getNumberOfLayers() {
        return layers.length;
    }

    @Override
    public void draw(Canvas c) {
        for (Layer y : layers) {
            if (y.d == null) continue;
            Rect b = getBounds();
            Rect r = new Rect(b.left + y.l, b.top + y.t, b.right - y.r, b.bottom - y.b);
            if (y.w >= 0 || y.h >= 0) {
                Rect out = new Rect();
                Gravity.apply(y.gravity == 0 ? Gravity.TOP | Gravity.LEFT : y.gravity, y.w < 0 ? r.width() : y.w,
                        y.h < 0 ? r.height() : y.h, r, out);
                r = out;
            }
            y.d.setBounds(r);
            y.d.draw(c);
        }
    }

    @Override
    public boolean setState(int[] s) {
        for (Layer y : layers) if (y.d != null) y.d.setState(s);
        return super.setState(s);
    }

    @Override
    public void setAlpha(int a) {
        for (Layer y : layers) if (y.d != null) y.d.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter f) {
    }

    @Override
    public int getOpacity() {
        return -3;
    }
}
