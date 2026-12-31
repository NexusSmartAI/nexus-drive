/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.LinearGradientPaint;
import java.awt.MultipleGradientPaint;
import java.awt.geom.Point2D;

public class LinearGradient extends Shader {
    private final float x0;
    private final float y0;
    private final float x1;
    private final float y1;
    private final int[] colors;
    private final float[] places;
    private final TileMode tile;

    public LinearGradient(float x0, float y0, float x1, float y1, int[] colors, float[] places, TileMode tile) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.colors = colors.clone();
        this.places = places == null ? null : places.clone();
        this.tile = tile;
    }

    public LinearGradient(float x0, float y0, float x1, float y1, int a, int b, TileMode tile) {
        this(x0, y0, x1, y1, new int[]{a, b}, null, tile);
    }

    @Override
    java.awt.Paint paint(int alpha, ColorFilter filter) {
        java.awt.Color[] c = colors(colors, alpha, filter);
        if (x0 == x1 && y0 == y1) return c[c.length - 1];
        return new LinearGradientPaint(new Point2D.Float(x0, y0), new Point2D.Float(x1, y1), places(places, c.length), c,
                cycle(tile), MultipleGradientPaint.ColorSpaceType.SRGB, place());
    }

    static MultipleGradientPaint.CycleMethod cycle(TileMode t) {
        return t == TileMode.REPEAT ? MultipleGradientPaint.CycleMethod.REPEAT : t == TileMode.MIRROR
                ? MultipleGradientPaint.CycleMethod.REFLECT : MultipleGradientPaint.CycleMethod.NO_CYCLE;
    }
}
