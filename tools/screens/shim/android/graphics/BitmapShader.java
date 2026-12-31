/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class BitmapShader extends Shader {
    private final Bitmap b;

    public BitmapShader(Bitmap b, TileMode x, TileMode y) {
        this.b = b;
    }

    @Override
    java.awt.Paint paint(int alpha, ColorFilter filter) {
        java.awt.geom.Rectangle2D r = place().createTransformedShape(
                new java.awt.Rectangle(0, 0, b.getWidth(), b.getHeight())).getBounds2D();
        return new java.awt.TexturePaint(Canvas.filtered(b.image, filter), r);
    }
}
