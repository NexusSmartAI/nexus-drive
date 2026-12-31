/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.PaintContext;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Transparency;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.ColorModel;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

/** Only the one way in which the app uses it: the first shader, as strong as the second one is there. */
public class ComposeShader extends Shader {
    private final Shader first;
    private final Shader second;

    public ComposeShader(Shader first, Shader second, PorterDuff.Mode mode) {
        if (mode != PorterDuff.Mode.DST_IN) throw new UnsupportedOperationException(mode.name());
        this.first = first;
        this.second = second;
    }

    @Override
    java.awt.Paint paint(int alpha, ColorFilter filter) {
        java.awt.Paint a = first.paint(alpha, filter);
        java.awt.Paint b = second.paint(255, null);
        return new java.awt.Paint() {
            @Override
            public PaintContext createContext(ColorModel cm, Rectangle device, Rectangle2D user, AffineTransform at, RenderingHints hints) {
                return new Both(a.createContext(cm, device, user, at, hints), b.createContext(cm, device, user, at, hints));
            }

            @Override
            public int getTransparency() {
                return Transparency.TRANSLUCENT;
            }
        };
    }

    private static final class Both implements PaintContext {
        private static final ColorModel MODEL = ColorModel.getRGBdefault();
        private final PaintContext a;
        private final PaintContext b;

        Both(PaintContext a, PaintContext b) {
            this.a = a;
            this.b = b;
        }

        @Override
        public void dispose() {
            a.dispose();
            b.dispose();
        }

        @Override
        public ColorModel getColorModel() {
            return MODEL;
        }

        @Override
        public Raster getRaster(int x, int y, int w, int h) {
            Raster p = a.getRaster(x, y, w, h);
            Raster q = b.getRaster(x, y, w, h);
            WritableRaster out = MODEL.createCompatibleWritableRaster(w, h);
            for (int j = 0; j < h; j++) {
                for (int i = 0; i < w; i++) {
                    int c = a.getColorModel().getRGB(p.getDataElements(i, j, null));
                    int s = b.getColorModel().getRGB(q.getDataElements(i, j, null)) >>> 24;
                    out.setDataElements(i, j, MODEL.getDataElements(c & 0xFFFFFF | (c >>> 24) * s / 255 << 24, null));
                }
            }
            return out;
        }
    }
}
