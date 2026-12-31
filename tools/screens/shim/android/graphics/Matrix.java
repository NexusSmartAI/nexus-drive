/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.geom.AffineTransform;

public class Matrix {
    AffineTransform t = new AffineTransform();

    public Matrix() {
    }

    public Matrix(Matrix m) {
        set(m);
    }

    public void set(Matrix m) {
        t = m == null ? new AffineTransform() : new AffineTransform(m.t);
    }

    public void reset() {
        t = new AffineTransform();
    }

    public void setTranslate(float x, float y) {
        t = AffineTransform.getTranslateInstance(x, y);
    }

    public void setScale(float x, float y) {
        t = AffineTransform.getScaleInstance(x, y);
    }

    public void setScale(float x, float y, float px, float py) {
        reset();
        preScale(x, y, px, py);
    }

    public void setRotate(float a) {
        t = AffineTransform.getRotateInstance(Math.toRadians(a));
    }

    public void setRotate(float a, float x, float y) {
        t = AffineTransform.getRotateInstance(Math.toRadians(a), x, y);
    }

    public boolean preScale(float x, float y) {
        t.scale(x, y);
        return true;
    }

    public boolean preScale(float x, float y, float px, float py) {
        t.translate(px, py);
        t.scale(x, y);
        t.translate(-px, -py);
        return true;
    }

    public boolean preTranslate(float x, float y) {
        t.translate(x, y);
        return true;
    }

    public boolean preRotate(float a) {
        t.rotate(Math.toRadians(a));
        return true;
    }

    public boolean postTranslate(float x, float y) {
        t.preConcatenate(AffineTransform.getTranslateInstance(x, y));
        return true;
    }

    public boolean postScale(float x, float y) {
        t.preConcatenate(AffineTransform.getScaleInstance(x, y));
        return true;
    }

    public boolean postRotate(float a) {
        t.preConcatenate(AffineTransform.getRotateInstance(Math.toRadians(a)));
        return true;
    }

    public boolean postRotate(float a, float x, float y) {
        t.preConcatenate(AffineTransform.getRotateInstance(Math.toRadians(a), x, y));
        return true;
    }

    public void mapPoints(float[] p) {
        t.transform(p, 0, p, 0, p.length / 2);
    }

    public void setValues(float[] v) {
        t = new AffineTransform(v[0], v[3], v[1], v[4], v[2], v[5]);
    }

    public void getValues(float[] v) {
        v[0] = (float) t.getScaleX();
        v[1] = (float) t.getShearX();
        v[2] = (float) t.getTranslateX();
        v[3] = (float) t.getShearY();
        v[4] = (float) t.getScaleY();
        v[5] = (float) t.getTranslateY();
        v[6] = v[7] = 0;
        v[8] = 1;
    }

    public boolean invert(Matrix to) {
        try {
            to.t = t.createInverse();
            return true;
        } catch (java.awt.geom.NoninvertibleTransformException e) {
            return false;
        }
    }
}
