/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

public class Shader {
    public enum TileMode { CLAMP, REPEAT, MIRROR, DECAL }

    Matrix local;

    public void setLocalMatrix(Matrix m) {
        local = m == null ? null : new Matrix(m);
    }

    public boolean getLocalMatrix(Matrix m) {
        if (local != null) m.set(local);
        return local != null;
    }

    java.awt.Paint paint(int alpha, ColorFilter filter) {
        return null;
    }

    java.awt.geom.AffineTransform place() {
        return local == null ? new java.awt.geom.AffineTransform() : local.t;
    }

    static java.awt.Color[] colors(int[] c, int alpha, ColorFilter filter) {
        java.awt.Color[] out = new java.awt.Color[c.length];
        for (int i = 0; i < c.length; i++) {
            int v = filter == null ? c[i] : filter.of(c[i]);
            out[i] = new java.awt.Color(v & 0xFFFFFF | (v >>> 24) * alpha / 255 << 24, true);
        }
        return out;
    }

    /** Java wants places that really grow. */
    static float[] places(float[] p, int n) {
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            out[i] = p == null ? i / (n - 1f) : Math.max(0, Math.min(1, p[i]));
            if (i > 0 && out[i] <= out[i - 1]) out[i] = Math.nextUp(out[i - 1]);
        }
        if (out[n - 1] > 1) for (int i = n - 1; i >= 0; i--) out[i] = Math.min(out[i], 1 - (n - 1 - i) * 1e-6f);
        return out;
    }
}
