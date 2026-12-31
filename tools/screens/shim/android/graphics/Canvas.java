/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/** The canvas of Android, drawn with Java2D. */
public class Canvas {
    private static final class Saved {
        AffineTransform at;
        Shape clip;
        /** Of saveLayer: what lies below, and how the layer comes back to it. */
        BufferedImage below;
        Paint paint;
    }

    private BufferedImage image;
    private Graphics2D g;
    private final Deque<Saved> stack = new ArrayDeque<>();

    public Canvas() {
    }

    public Canvas(Bitmap b) {
        setBitmap(b);
    }

    public void setBitmap(Bitmap b) {
        stack.clear();
        if (b != null) use(b.image);
    }

    private void use(BufferedImage i) {
        image = i;
        g = i.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    public int getWidth() {
        return image.getWidth();
    }

    public int getHeight() {
        return image.getHeight();
    }

    public boolean isHardwareAccelerated() {
        return false;
    }

    // ---- State

    public int save() {
        Saved s = new Saved();
        s.at = g.getTransform();
        s.clip = g.getClip();
        stack.push(s);
        return stack.size();
    }

    public int saveLayer(RectF r, Paint p) {
        int n = save();
        Saved s = stack.peek();
        s.below = image;
        s.paint = p == null ? new Paint() : new Paint(p);
        use(new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB));
        g.setTransform(s.at);
        g.setClip(s.clip);
        return n;
    }

    public int saveLayer(float l, float t, float r, float b, Paint p) {
        return saveLayer(null, p);
    }

    public int saveLayerAlpha(float l, float t, float r, float b, int alpha) {
        Paint p = new Paint();
        p.setAlpha(alpha);
        return saveLayer(null, p);
    }

    public int saveLayerAlpha(RectF r, int alpha) {
        return saveLayerAlpha(0, 0, 0, 0, alpha);
    }

    public void restore() {
        if (stack.isEmpty()) throw new IllegalStateException("Underflow in restore");
        Saved s = stack.pop();
        if (s.below != null) {
            BufferedImage layer = image;
            use(s.below);
            g.setComposite(composite(s.paint));
            g.drawImage(filtered(layer, s.paint.filter), 0, 0, null);
            g.setComposite(AlphaComposite.SrcOver);
        }
        g.setTransform(s.at);
        g.setClip(s.clip);
    }

    public int getSaveCount() {
        return stack.size() + 1;
    }

    public void restoreToCount(int n) {
        while (getSaveCount() > n) restore();
    }

    public void translate(float x, float y) {
        g.translate(x, y);
    }

    public void scale(float x, float y) {
        g.scale(x, y);
    }

    public final void scale(float x, float y, float px, float py) {
        g.translate(px, py);
        g.scale(x, y);
        g.translate(-px, -py);
    }

    public void rotate(float a) {
        g.rotate(Math.toRadians(a));
    }

    public final void rotate(float a, float x, float y) {
        g.rotate(Math.toRadians(a), x, y);
    }

    public void concat(Matrix m) {
        g.transform(m.t);
    }

    public void setMatrix(Matrix m) {
        g.setTransform(m == null ? new AffineTransform() : m.t);
    }

    private boolean clip(Shape s) {
        g.clip(s);
        return !g.getClip().getBounds().isEmpty();
    }

    public boolean clipRect(float l, float t, float r, float b) {
        return clip(new Rectangle2D.Float(l, t, r - l, b - t));
    }

    public boolean clipRect(int l, int t, int r, int b) {
        return clipRect((float) l, t, r, b);
    }

    public boolean clipRect(Rect r) {
        return clipRect((float) r.left, r.top, r.right, r.bottom);
    }

    public boolean clipRect(RectF r) {
        return clipRect(r.left, r.top, r.right, r.bottom);
    }

    public boolean clipPath(Path p) {
        return clip(p.p);
    }

    public boolean clipOutPath(Path p) {
        Area a = new Area(g.getClip() == null ? all() : g.getClip());
        a.subtract(new Area(p.p));
        g.setClip(a);
        return true;
    }

    private Shape all() {
        Rectangle2D whole = new Rectangle2D.Float(0, 0, image.getWidth(), image.getHeight());
        try {
            return g.getTransform().createInverse().createTransformedShape(whole);
        } catch (NoninvertibleTransformException e) {
            return new Rectangle2D.Float();
        }
    }

    public boolean getClipBounds(Rect out) {
        java.awt.Rectangle r = (g.getClip() == null ? all() : g.getClip()).getBounds();
        out.set(r.x, r.y, r.x + r.width, r.y + r.height);
        return !out.isEmpty();
    }

    public final Rect getClipBounds() {
        Rect r = new Rect();
        getClipBounds(r);
        return r;
    }

    public boolean quickReject(float l, float t, float r, float b) {
        Rect c = getClipBounds();
        return r <= c.left || l >= c.right || b <= c.top || t >= c.bottom;
    }

    // ---- Drawing

    public void drawColor(int c) {
        drawColor(c, PorterDuff.Mode.SRC_OVER);
    }

    public void drawColor(int c, PorterDuff.Mode mode) {
        Paint p = new Paint();
        p.setColor(c);
        p.setXfermode(new PorterDuffXfermode(mode));
        shape(all(), p);
    }

    public void drawPaint(Paint p) {
        shape(all(), p);
    }

    public void drawRect(float l, float t, float r, float b, Paint p) {
        shape(new Rectangle2D.Float(Math.min(l, r), Math.min(t, b), Math.abs(r - l), Math.abs(b - t)), p);
    }

    public void drawRect(RectF r, Paint p) {
        drawRect(r.left, r.top, r.right, r.bottom, p);
    }

    public void drawRect(Rect r, Paint p) {
        drawRect(r.left, r.top, r.right, r.bottom, p);
    }

    public void drawRoundRect(RectF r, float rx, float ry, Paint p) {
        drawRoundRect(r.left, r.top, r.right, r.bottom, rx, ry, p);
    }

    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        shape(new RoundRectangle2D.Float(l, t, r - l, b - t, 2 * Math.max(0, rx), 2 * Math.max(0, ry)), p);
    }

    public void drawCircle(float x, float y, float r, Paint p) {
        if (r > 0) shape(new Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r), p);
    }

    public void drawOval(RectF r, Paint p) {
        drawOval(r.left, r.top, r.right, r.bottom, p);
    }

    public void drawOval(float l, float t, float r, float b, Paint p) {
        shape(new Ellipse2D.Float(l, t, r - l, b - t), p);
    }

    public void drawArc(RectF r, float from, float sweep, boolean middle, Paint p) {
        shape(Path.arc(r, from, sweep, middle ? java.awt.geom.Arc2D.PIE : java.awt.geom.Arc2D.OPEN), p);
    }

    public void drawArc(float l, float t, float r, float b, float from, float sweep, boolean middle, Paint p) {
        drawArc(new RectF(l, t, r, b), from, sweep, middle, p);
    }

    public void drawLine(float a, float b, float c, float d, Paint p) {
        line(new Line2D.Float(a, b, c, d), p);
    }

    public void drawLines(float[] v, int from, int count, Paint p) {
        for (int i = from; i + 3 < from + count; i += 4) drawLine(v[i], v[i + 1], v[i + 2], v[i + 3], p);
    }

    public void drawLines(float[] v, Paint p) {
        drawLines(v, 0, v.length, p);
    }

    public void drawPoint(float x, float y, Paint p) {
        line(new Line2D.Float(x, y, x, y), p);
    }

    private void line(Shape s, Paint p) {
        Paint q = new Paint(p);
        q.style = Paint.Style.STROKE;
        shape(s, q);
    }

    public void drawPath(Path path, Paint p) {
        shape(path.p, p);
    }

    public void drawText(String s, float x, float y, Paint p) {
        if (s.isEmpty()) return;
        float w = p.align == Paint.Align.LEFT ? 0 : p.measureText(s);
        float left = p.align == Paint.Align.CENTER ? x - w / 2 : x - w;
        AffineTransform at = AffineTransform.getTranslateInstance(left, y);
        at.scale(p.textScale, 1);
        shape(at.createTransformedShape(p.font().createGlyphVector(Paint.PLACE, s).getOutline()), p);
    }

    public void drawText(String s, int from, int to, float x, float y, Paint p) {
        drawText(s.substring(from, to), x, y, p);
    }

    public void drawText(CharSequence s, int from, int to, float x, float y, Paint p) {
        drawText(s.subSequence(from, to).toString(), x, y, p);
    }

    public void drawText(char[] s, int from, int count, float x, float y, Paint p) {
        drawText(new String(s, from, count), x, y, p);
    }

    public void drawBitmap(Bitmap b, float x, float y, Paint p) {
        drawBitmap(b, null, new RectF(x, y, x + b.getWidth(), y + b.getHeight()), p);
    }

    public void drawBitmap(Bitmap b, Rect from, Rect to, Paint p) {
        drawBitmap(b, from, new RectF(to), p);
    }

    public void drawBitmap(Bitmap b, Matrix m, Paint p) {
        AffineTransform at = g.getTransform();
        g.transform(m.t);
        drawBitmap(b, 0, 0, p);
        g.setTransform(at);
    }

    public void drawBitmap(Bitmap b, Rect from, RectF to, Paint p) {
        BufferedImage i = b.image;
        if (from != null) i = i.getSubimage(from.left, from.top, from.width(), from.height());
        if (p != null) {
            i = filtered(i, p.filter);
            g.setComposite(composite(p));
        }
        AffineTransform t = AffineTransform.getTranslateInstance(to.left, to.top);
        t.scale(to.width() / i.getWidth(), to.height() / i.getHeight());
        g.drawImage(i, t, null);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void shape(Shape s, Paint p) {
        Shape all = s;
        if (p.style != Paint.Style.FILL) {
            // A line of no width is one pixel wide.
            Paint q = p;
            if (p.width == 0) {
                q = new Paint(p);
                q.width = (float) (1 / Math.max(1e-6, Math.sqrt(Math.abs(g.getTransform().getDeterminant()))));
            }
            all = q.stroke().createStrokedShape(s);
            if (p.style == Paint.Style.FILL_AND_STROKE) {
                Area a = new Area(all);
                a.add(new Area(s));
                all = a;
            }
        }
        java.awt.Paint fill = null;
        if (p.shader != null) fill = p.shader.paint(p.getAlpha(), p.filter);
        if (fill == null) fill = new java.awt.Color(p.filter == null ? p.color : p.filter.of(p.color), true);
        if (p.mask instanceof BlurMaskFilter) {
            blurred(all, fill, ((BlurMaskFilter) p.mask).sigma);
            return;
        }
        if (p.mode != null) g.setComposite(composite(new PorterDuffXfermode(((PorterDuffXfermode) p.mode).mode), 1));
        g.setPaint(fill);
        g.fill(all);
        g.setComposite(AlphaComposite.SrcOver);
    }

    private static AlphaComposite composite(Paint p) {
        return composite((PorterDuffXfermode) p.mode, p.getAlpha() / 255f);
    }

    private static AlphaComposite composite(PorterDuffXfermode x, float alpha) {
        int rule = AlphaComposite.SRC_OVER;
        if (x != null) {
            switch (x.mode) {
                case CLEAR: rule = AlphaComposite.CLEAR; break;
                case SRC: rule = AlphaComposite.SRC; break;
                case SRC_IN: rule = AlphaComposite.SRC_IN; break;
                case SRC_ATOP: rule = AlphaComposite.SRC_ATOP; break;
                case SRC_OUT: rule = AlphaComposite.SRC_OUT; break;
                case DST_IN: rule = AlphaComposite.DST_IN; break;
                case DST_OUT: rule = AlphaComposite.DST_OUT; break;
                case DST_OVER: rule = AlphaComposite.DST_OVER; break;
                default: break;
            }
        }
        return AlphaComposite.getInstance(rule, alpha);
    }

    static BufferedImage filtered(BufferedImage i, ColorFilter f) {
        if (f == null) return i;
        BufferedImage out = new BufferedImage(i.getWidth(), i.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < i.getHeight(); y++) {
            for (int x = 0; x < i.getWidth(); x++) {
                int c = i.getRGB(x, y);
                if (c >>> 24 != 0) out.setRGB(x, y, f.of(c));
            }
        }
        return out;
    }

    /** The shape as a mask, softened, and the paint seen through it. */
    private void blurred(Shape s, java.awt.Paint fill, float sigma) {
        AffineTransform at = g.getTransform();
        double soft = sigma * Math.sqrt(Math.abs(at.getDeterminant()));
        Shape device = at.createTransformedShape(s);
        int far = (int) Math.ceil(3 * soft) + 1;
        java.awt.Rectangle seen = new java.awt.Rectangle(0, 0, image.getWidth(), image.getHeight());
        if (g.getClip() != null) seen = seen.intersection(at.createTransformedShape(g.getClip()).getBounds());
        java.awt.Rectangle b = device.getBounds();
        b.grow(far, far);
        b = b.intersection(seen);
        if (b.isEmpty()) return;
        // The part around it counts too, because its softness reaches into what is seen.
        java.awt.Rectangle m = new java.awt.Rectangle(b);
        m.grow(far, far);
        BufferedImage mask = new BufferedImage(m.width, m.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D q = mask.createGraphics();
        q.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        q.translate(-m.x, -m.y);
        q.setColor(java.awt.Color.BLACK);
        q.fill(device);
        float[] a = new float[m.width * m.height];
        int[] raw = mask.getRGB(0, 0, m.width, m.height, null, 0, m.width);
        for (int i = 0; i < raw.length; i++) a[i] = raw[i] >>> 24;
        a = soften(a, m.width, m.height, soft);
        BufferedImage color = new BufferedImage(b.width, b.height, BufferedImage.TYPE_INT_ARGB);
        q = color.createGraphics();
        q.translate(-b.x, -b.y);
        q.transform(at);
        q.setPaint(fill);
        Shape clip = q.getClip();
        q.setClip(clip);
        AffineTransform back = q.getTransform();
        try {
            q.fill(back.createInverse().createTransformedShape(new java.awt.Rectangle(0, 0, b.width, b.height)));
        } catch (NoninvertibleTransformException e) {
            return;
        }
        for (int y = 0; y < b.height; y++) {
            for (int x = 0; x < b.width; x++) {
                int c = color.getRGB(x, y);
                float v = a[(y + b.y - m.y) * m.width + x + b.x - m.x] / 255;
                color.setRGB(x, y, c & 0xFFFFFF | Math.round((c >>> 24) * v) << 24);
            }
        }
        Shape old = g.getClip();
        g.setTransform(new AffineTransform());
        g.drawImage(color, b.x, b.y, null);
        g.setTransform(at);
        g.setClip(old);
    }

    private static float[] soften(float[] in, int w, int h, double sigma) {
        int r = (int) Math.ceil(3 * sigma);
        float[] k = new float[2 * r + 1];
        float sum = 0;
        for (int i = -r; i <= r; i++) sum += k[i + r] = (float) Math.exp(-i * i / (2 * sigma * sigma));
        float[] one = new float[in.length];
        float[] two = new float[in.length];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float v = 0;
                for (int i = Math.max(-r, -x); i <= Math.min(r, w - 1 - x); i++) v += k[i + r] * in[y * w + x + i];
                one[y * w + x] = v / sum;
            }
        }
        for (int y = 0; y < h; y++) {
            for (int i = Math.max(-r, -y); i <= Math.min(r, h - 1 - y); i++) {
                float f = k[i + r] / sum;
                for (int x = 0; x < w; x++) two[y * w + x] += f * one[(y + i) * w + x];
            }
        }
        return two;
    }
}
