/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

public class BitmapFactory {
    public static class Options {
        public boolean inJustDecodeBounds;
        public int inSampleSize;
        public int outWidth;
        public int outHeight;
        public Bitmap.Config inPreferredConfig;
        public Bitmap inBitmap;
        public boolean inMutable;
    }

    public static Bitmap decodeByteArray(byte[] b, int from, int n) {
        return decodeStream(new ByteArrayInputStream(b, from, n));
    }

    public static Bitmap decodeByteArray(byte[] b, int from, int n, Options o) {
        return decodeByteArray(b, from, n);
    }

    public static Bitmap decodeStream(InputStream in) {
        try {
            java.awt.image.BufferedImage i = javax.imageio.ImageIO.read(in);
            return i == null ? null : Bitmap.of(i);
        } catch (java.io.IOException e) {
            return null;
        }
    }
}
