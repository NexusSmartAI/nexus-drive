/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;

public class RadialGradient extends Shader {
    private final float x;
    private final float y;
    private final float r;
    private final int[] colors;
    private final float[] places;
    private final TileMode tile;

    public RadialGradient(float x, float y, float r, int[] colors, float[] places, TileMode tile) {
        if (r <= 0) throw new IllegalArgumentException("radius must be > 0");
        this.x = x;
        this.y = y;
        this.r = r;
        this.colors = colors.clone();
        this.places = places == null ? null : places.clone();
        this.tile = tile;
    }

    public RadialGradient(float x, float y, float r, int a, int b, TileMode tile) {
        this(x, y, r, new int[]{a, b}, null, tile);
    }

    @Override
    java.awt.Paint paint(int alpha, ColorFilter filter) {
        java.awt.Color[] c = colors(colors, alpha, filter);
        Point2D at = new Point2D.Float(x, y);
        return new RadialGradientPaint(at, r, at, places(places, c.length), c, LinearGradient.cycle(tile),
                MultipleGradientPaint.ColorSpaceType.SRGB, place());
    }
}
