/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

public class Path {
    public enum FillType { WINDING, EVEN_ODD, INVERSE_WINDING, INVERSE_EVEN_ODD }

    public enum Direction { CW, CCW }

    public enum Op { DIFFERENCE, INTERSECT, UNION, XOR, REVERSE_DIFFERENCE }

    Path2D.Float p = new Path2D.Float();

    public Path() {
    }

    public Path(Path o) {
        p = (Path2D.Float) o.p.clone();
    }

    public void set(Path o) {
        p = (Path2D.Float) o.p.clone();
    }

    public void reset() {
        p = new Path2D.Float();
    }

    public void rewind() {
        int rule = p.getWindingRule();
        p = new Path2D.Float(rule);
    }

    public boolean isEmpty() {
        return p.getCurrentPoint() == null;
    }

    public void setFillType(FillType t) {
        p.setWindingRule(t == FillType.EVEN_ODD ? Path2D.WIND_EVEN_ODD : Path2D.WIND_NON_ZERO);
    }

    private Point2D at() {
        if (p.getCurrentPoint() == null) p.moveTo(0, 0);
        return p.getCurrentPoint();
    }

    public void moveTo(float x, float y) {
        p.moveTo(x, y);
    }

    public void lineTo(float x, float y) {
        at();
        p.lineTo(x, y);
    }

    public void quadTo(float a, float b, float x, float y) {
        at();
        p.quadTo(a, b, x, y);
    }

    public void cubicTo(float a, float b, float c, float d, float x, float y) {
        at();
        p.curveTo(a, b, c, d, x, y);
    }

    public void rMoveTo(float x, float y) {
        Point2D o = at();
        p.moveTo(o.getX() + x, o.getY() + y);
    }

    public void rLineTo(float x, float y) {
        Point2D o = at();
        p.lineTo(o.getX() + x, o.getY() + y);
    }

    public void rQuadTo(float a, float b, float x, float y) {
        Point2D o = at();
        p.quadTo(o.getX() + a, o.getY() + b, o.getX() + x, o.getY() + y);
    }

    public void rCubicTo(float a, float b, float c, float d, float x, float y) {
        Point2D o = at();
        p.curveTo(o.getX() + a, o.getY() + b, o.getX() + c, o.getY() + d, o.getX() + x, o.getY() + y);
    }

    public void close() {
        if (p.getCurrentPoint() != null) p.closePath();
    }

    static Arc2D arc(RectF r, float from, float sweep, int type) {
        return new Arc2D.Float(r.left, r.top, r.width(), r.height(), -from, -sweep, type);
    }

    public void addArc(RectF r, float from, float sweep) {
        p.append(arc(r, from, sweep, Arc2D.OPEN), false);
    }

    public void addArc(float l, float t, float r, float b, float from, float sweep) {
        addArc(new RectF(l, t, r, b), from, sweep);
    }

    public void arcTo(RectF r, float from, float sweep) {
        arcTo(r, from, sweep, false);
    }

    public void arcTo(RectF r, float from, float sweep, boolean fresh) {
        p.append(arc(r, from, sweep, Arc2D.OPEN), !fresh && p.getCurrentPoint() != null);
    }

    public void arcTo(float l, float t, float r, float b, float from, float sweep, boolean fresh) {
        arcTo(new RectF(l, t, r, b), from, sweep, fresh);
    }

    public void addRect(RectF r, Direction d) {
        addRect(r.left, r.top, r.right, r.bottom, d);
    }

    public void addRect(float l, float t, float r, float b, Direction d) {
        p.append(new Rectangle2D.Float(l, t, r - l, b - t), false);
    }

    public void addOval(RectF r, Direction d) {
        p.append(new Ellipse2D.Float(r.left, r.top, r.width(), r.height()), false);
    }

    public void addOval(float l, float t, float r, float b, Direction d) {
        addOval(new RectF(l, t, r, b), d);
    }

    public void addCircle(float x, float y, float r, Direction d) {
        p.append(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), false);
    }

    public void addRoundRect(RectF r, float rx, float ry, Direction d) {
        p.append(new RoundRectangle2D.Float(r.left, r.top, r.width(), r.height(), 2 * rx, 2 * ry), false);
    }

    public void addRoundRect(float l, float t, float r, float b, float rx, float ry, Direction d) {
        addRoundRect(new RectF(l, t, r, b), rx, ry, d);
    }

    /** Four corners, each with x and y. */
    public void addRoundRect(RectF r, float[] q, Direction d) {
        float k = 0.5523f;
        p.moveTo(r.left + q[0], r.top);
        p.lineTo(r.right - q[2], r.top);
        p.curveTo(r.right - q[2] * (1 - k), r.top, r.right, r.top + q[3] * (1 - k), r.right, r.top + q[3]);
        p.lineTo(r.right, r.bottom - q[5]);
        p.curveTo(r.right, r.bottom - q[5] * (1 - k), r.right - q[4] * (1 - k), r.bottom, r.right - q[4], r.bottom);
        p.lineTo(r.left + q[6], r.bottom);
        p.curveTo(r.left + q[6] * (1 - k), r.bottom, r.left, r.bottom - q[7] * (1 - k), r.left, r.bottom - q[7]);
        p.lineTo(r.left, r.top + q[1]);
        p.curveTo(r.left, r.top + q[1] * (1 - k), r.left + q[0] * (1 - k), r.top, r.left + q[0], r.top);
        p.closePath();
    }

    public void addPath(Path o) {
        p.append(o.p, false);
    }

    public void addPath(Path o, float dx, float dy) {
        p.append(o.p.createTransformedShape(AffineTransform.getTranslateInstance(dx, dy)), false);
    }

    public void addPath(Path o, Matrix m) {
        p.append(o.p.createTransformedShape(m.t), false);
    }

    public void offset(float dx, float dy) {
        p.transform(AffineTransform.getTranslateInstance(dx, dy));
    }

    public void transform(Matrix m) {
        p.transform(m.t);
    }

    public void transform(Matrix m, Path to) {
        if (to == null) transform(m);
        else {
            to.p = (Path2D.Float) p.clone();
            to.p.transform(m.t);
        }
    }

    public void computeBounds(RectF out, boolean exact) {
        Rectangle2D b = p.getBounds2D();
        out.set((float) b.getX(), (float) b.getY(), (float) b.getMaxX(), (float) b.getMaxY());
    }

    public boolean op(Path o, Op op) {
        return op(this, o, op);
    }

    public boolean op(Path one, Path two, Op op) {
        Area a = new Area(one.p);
        Area b = new Area(two.p);
        if (op == Op.DIFFERENCE) a.subtract(b);
        else if (op == Op.INTERSECT) a.intersect(b);
        else if (op == Op.UNION) a.add(b);
        else if (op == Op.XOR) a.exclusiveOr(b);
        else {
            b.subtract(a);
            a = b;
        }
        p = new Path2D.Float((Shape) a);
        return true;
    }
}
