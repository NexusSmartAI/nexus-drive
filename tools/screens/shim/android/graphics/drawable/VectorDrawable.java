/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;

import org.w3c.dom.Element;
import org.w3c.dom.Node;

import java.io.File;
import java.util.function.IntUnaryOperator;

/** Reads the file of the sources each time. Groups can move, scale and turn. */
public class VectorDrawable extends Drawable {
    private final Element root;
    private final float density;
    private int alpha = 255;

    public VectorDrawable() {
        this(null, 1);
    }

    VectorDrawable(Element root, float density) {
        this.root = root;
        this.density = density;
    }

    /** @return any drawable that such a file can hold, or null */
    public static Drawable read(File f, float density) {
        try {
            Element e = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getDocumentElement();
            return e.getTagName().equals("vector") ? new VectorDrawable(e, density) : null;
        } catch (Exception e) {
            throw new IllegalStateException(f.toString(), e);
        }
    }

    private static float number(Element e, String name, float other) {
        String v = e.getAttribute("android:" + name);
        return v.isEmpty() ? other : Float.parseFloat(v.replace("dp", ""));
    }

    private static int color(String s) {
        if (!s.startsWith("#")) return 0xFFFFFFFF;
        return android.graphics.Color.parseColor(s);
    }

    @Override
    public int getIntrinsicWidth() {
        return Math.round(number(root, "width", 24) * density);
    }

    @Override
    public int getIntrinsicHeight() {
        return Math.round(number(root, "height", 24) * density);
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        c.save();
        c.translate(b.left, b.top);
        c.scale(b.width() / number(root, "viewportWidth", 24), b.height() / number(root, "viewportHeight", 24));
        IntUnaryOperator tint = v -> filter == null ? v : one(v);
        group(c, root, tint);
        c.restore();
    }

    private int one(int color) {
        // Through a paint, because of() belongs to another package.
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(1, 1, null);
        Paint p = new Paint();
        p.setColor(color);
        p.setColorFilter(filter);
        new Canvas(b).drawRect(0, 0, 1, 1, p);
        return b.getPixel(0, 0);
    }

    private void group(Canvas c, Element g, IntUnaryOperator tint) {
        for (Node n = g.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element)) continue;
            Element e = (Element) n;
            if (e.getTagName().equals("group")) {
                c.save();
                float px = number(e, "pivotX", 0);
                float py = number(e, "pivotY", 0);
                c.translate(px + number(e, "translateX", 0), py + number(e, "translateY", 0));
                c.rotate(number(e, "rotation", 0));
                c.scale(number(e, "scaleX", 1), number(e, "scaleY", 1));
                c.translate(-px, -py);
                group(c, e, tint);
                c.restore();
            } else if (e.getTagName().equals("path")) {
                path(c, e, tint);
            }
        }
    }

    private void path(Canvas c, Element e, IntUnaryOperator tint) {
        Path p = com.hadesvault.nexusdrive.core.Shapes.path(smooth(e.getAttribute("android:pathData")));
        if (e.getAttribute("android:fillType").equals("evenOdd")) p.setFillType(Path.FillType.EVEN_ODD);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        String fill = e.getAttribute("android:fillColor");
        if (!fill.isEmpty()) {
            paint.setColor(tint.applyAsInt(color(fill)));
            fade(paint, number(e, "fillAlpha", 1));
            c.drawPath(p, paint);
        }
        String line = e.getAttribute("android:strokeColor");
        if (line.isEmpty()) return;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(number(e, "strokeWidth", 0));
        paint.setStrokeCap(e.getAttribute("android:strokeLineCap").equals("round") ? Paint.Cap.ROUND : Paint.Cap.BUTT);
        paint.setStrokeJoin(e.getAttribute("android:strokeLineJoin").equals("round") ? Paint.Join.ROUND : Paint.Join.MITER);
        paint.setColor(tint.applyAsInt(color(line)));
        fade(paint, number(e, "strokeAlpha", 1));
        c.drawPath(p, paint);
    }

    private void fade(Paint p, float share) {
        p.setAlpha(Math.round(p.getAlpha() * share * alpha / 255));
    }

    /** Only the signs of this project: "s" after "c", written as "c" with the mirrored point. */
    private static String smooth(String d) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[a-zA-Z][^a-zA-Z]*").matcher(d);
        StringBuilder out = new StringBuilder();
        double dx = 0;
        double dy = 0;
        while (m.find()) {
            String s = m.group();
            char k = s.charAt(0);
            java.util.List<Double> v = new java.util.ArrayList<>();
            java.util.regex.Matcher n = java.util.regex.Pattern.compile("-?(\\d+\\.?\\d*|\\.\\d+)").matcher(s);
            while (n.find()) v.add(Double.parseDouble(n.group()));
            if (k == 's') {
                for (int i = 0; i + 3 < v.size(); i += 4) {
                    out.append("c").append(dx).append(' ').append(dy);
                    for (int j = 0; j < 4; j++) out.append(' ').append(v.get(i + j));
                    dx = v.get(i + 2) - v.get(i);
                    dy = v.get(i + 3) - v.get(i + 1);
                }
                continue;
            }
            if (k == 'S') throw new IllegalArgumentException("S in " + d);
            int z = v.size();
            dx = k == 'c' ? v.get(z - 2) - v.get(z - 4) : 0;
            dy = k == 'c' ? v.get(z - 1) - v.get(z - 3) : 0;
            out.append(s);
        }
        return out.toString();
    }

    @Override
    public void setAlpha(int a) {
        alpha = a;
    }

    @Override
    public void setColorFilter(ColorFilter f) {
        filter = f;
    }

    @Override
    public int getOpacity() {
        return -3;
    }
}
