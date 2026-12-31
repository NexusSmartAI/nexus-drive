/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.geom.Rectangle2D;
import java.util.Map;

public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1;
    public static final int FILTER_BITMAP_FLAG = 2;
    public static final int DITHER_FLAG = 4;
    static final FontRenderContext PLACE = new FontRenderContext(null, true, true);

    public enum Style { FILL, STROKE, FILL_AND_STROKE }

    public enum Cap { BUTT, ROUND, SQUARE }

    public enum Join { MITER, ROUND, BEVEL }

    public enum Align { LEFT, CENTER, RIGHT }

    public static class FontMetrics {
        public float top;
        public float ascent;
        public float descent;
        public float bottom;
        public float leading;
    }

    public static class FontMetricsInt {
        public int top;
        public int ascent;
        public int descent;
        public int bottom;
        public int leading;
    }

    int flags;
    int color = 0xFF000000;
    Style style = Style.FILL;
    Cap cap = Cap.BUTT;
    Join join = Join.MITER;
    float width;
    Shader shader;
    MaskFilter mask;
    ColorFilter filter;
    Xfermode mode;
    PathEffect effect;
    float textSize = 12;
    float textScale = 1;
    float letterSpacing;
    boolean fakeBold;
    Typeface typeface;
    Align align = Align.LEFT;

    public Paint() {
    }

    public Paint(int flags) {
        this.flags = flags;
    }

    public Paint(Paint p) {
        set(p);
    }

    public void set(Paint p) {
        flags = p.flags;
        color = p.color;
        style = p.style;
        cap = p.cap;
        join = p.join;
        width = p.width;
        shader = p.shader;
        mask = p.mask;
        filter = p.filter;
        mode = p.mode;
        effect = p.effect;
        textSize = p.textSize;
        textScale = p.textScale;
        letterSpacing = p.letterSpacing;
        fakeBold = p.fakeBold;
        typeface = p.typeface;
        align = p.align;
    }

    public void reset() {
        set(new Paint());
    }

    public int getFlags() {
        return flags;
    }

    public void setFlags(int f) {
        flags = f;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int c) {
        color = c;
    }

    public int getAlpha() {
        return color >>> 24;
    }

    public void setAlpha(int a) {
        color = color & 0xFFFFFF | a << 24;
    }

    public void setARGB(int a, int r, int g, int b) {
        color = a << 24 | r << 16 | g << 8 | b;
    }

    public Style getStyle() {
        return style;
    }

    public void setStyle(Style s) {
        style = s;
    }

    public void setStrokeCap(Cap c) {
        cap = c;
    }

    public void setStrokeJoin(Join j) {
        join = j;
    }

    public float getStrokeWidth() {
        return width;
    }

    public void setStrokeWidth(float w) {
        width = w;
    }

    public Shader getShader() {
        return shader;
    }

    public Shader setShader(Shader s) {
        shader = s;
        return s;
    }

    public MaskFilter setMaskFilter(MaskFilter m) {
        mask = m;
        return m;
    }

    public ColorFilter getColorFilter() {
        return filter;
    }

    public ColorFilter setColorFilter(ColorFilter f) {
        filter = f;
        return f;
    }

    public Xfermode setXfermode(Xfermode x) {
        mode = x;
        return x;
    }

    public PathEffect setPathEffect(PathEffect e) {
        effect = e;
        return e;
    }

    public float getTextSize() {
        return textSize;
    }

    public void setTextSize(float s) {
        textSize = s;
    }

    public float getTextScaleX() {
        return textScale;
    }

    public void setTextScaleX(float s) {
        textScale = s;
    }

    public void setLetterSpacing(float s) {
        letterSpacing = s;
    }

    public void setFakeBoldText(boolean on) {
        fakeBold = on;
    }

    public Typeface getTypeface() {
        return typeface;
    }

    public Typeface setTypeface(Typeface t) {
        typeface = t;
        return t;
    }

    public Align getTextAlign() {
        return align;
    }

    public void setTextAlign(Align a) {
        align = a;
    }

    Font font() {
        Font f = (typeface == null ? Typeface.DEFAULT : typeface).font.deriveFont(textSize);
        return letterSpacing == 0 ? f : f.deriveFont(Map.of(TextAttribute.TRACKING, letterSpacing));
    }

    java.awt.Stroke stroke() {
        int c = cap == Cap.BUTT ? BasicStroke.CAP_BUTT : cap == Cap.ROUND ? BasicStroke.CAP_ROUND : BasicStroke.CAP_SQUARE;
        int j = join == Join.MITER ? BasicStroke.JOIN_MITER : join == Join.ROUND ? BasicStroke.JOIN_ROUND : BasicStroke.JOIN_BEVEL;
        float[] dash = effect instanceof DashPathEffect ? ((DashPathEffect) effect).on : null;
        return new BasicStroke(width, c, j, 4, dash, 0);
    }

    public float measureText(String s) {
        return (float) (font().getStringBounds(s, PLACE).getWidth() * textScale);
    }

    public float measureText(String s, int from, int to) {
        return measureText(s.substring(from, to));
    }

    public float measureText(CharSequence s, int from, int to) {
        return measureText(s.subSequence(from, to).toString());
    }

    public float measureText(char[] s, int from, int count) {
        return measureText(new String(s, from, count));
    }

    public int breakText(String s, boolean forwards, float max, float[] out) {
        int n = 0;
        while (n < s.length() && measureText(s.substring(0, n + 1)) <= max) n++;
        if (out != null) out[0] = measureText(s.substring(0, n));
        return n;
    }

    public void getTextBounds(String s, int from, int to, Rect out) {
        Rectangle2D b = font().createGlyphVector(PLACE, s.substring(from, to)).getVisualBounds();
        out.set((int) Math.floor(b.getX()), (int) Math.floor(b.getY()), (int) Math.ceil(b.getMaxX()), (int) Math.ceil(b.getMaxY()));
    }

    public void getTextBounds(char[] s, int from, int count, Rect out) {
        getTextBounds(new String(s, from, count), 0, count, out);
    }

    /** Roboto, as Android gives it. */
    public float ascent() {
        return -0.9277f * textSize;
    }

    public float descent() {
        return 0.2441f * textSize;
    }

    public float getFontMetrics(FontMetrics m) {
        if (m != null) {
            m.top = -1.0562f * textSize;
            m.ascent = ascent();
            m.descent = descent();
            m.bottom = 0.271f * textSize;
        }
        return descent() - ascent();
    }

    public FontMetrics getFontMetrics() {
        FontMetrics m = new FontMetrics();
        getFontMetrics(m);
        return m;
    }

    public int getFontMetricsInt(FontMetricsInt m) {
        if (m != null) {
            m.top = Math.round(-1.0562f * textSize);
            m.ascent = Math.round(ascent());
            m.descent = Math.round(descent());
            m.bottom = Math.round(0.271f * textSize);
        }
        return Math.round(descent()) - Math.round(ascent());
    }

    public FontMetricsInt getFontMetricsInt() {
        FontMetricsInt m = new FontMetricsInt();
        getFontMetricsInt(m);
        return m;
    }

    public float getFontSpacing() {
        return descent() - ascent();
    }
}
