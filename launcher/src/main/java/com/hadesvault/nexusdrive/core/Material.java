/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Tiles, keys, sunken fields and rings with their light and shadow. For drawing into a bitmap in the background: it allocates,
 * and blurred shadows do not exist on a canvas of the graphics chip. Measures are in pixels, given as left, top, width and
 * height; what belongs to the material itself, such as the reach of a shadow, is in dp.
 */
public final class Material {
    /** Shadow of a tile on the ground, and close to its edge. */
    private static final float SHADOW = 0.5f;
    private static final float CONTACT = 0.4f;
    /** Shadow of the edge into a sunken field. */
    public static final float INNER = 0.42f;

    public final Canvas canvas;
    public final Palette p;
    /** Pixels of one dp. */
    public final float dp;
    private final int screenWidth;
    private final int screenHeight;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final RectF box = new RectF();
    /** Made when the first tile over a landscape needs it. */
    private Landscape landscape;

    /** @param width of the whole screen: the landscape goes through all tiles */
    public Material(Canvas canvas, Palette p, float dp, int width, int height) {
        this.canvas = canvas;
        this.p = p;
        this.dp = dp;
        screenWidth = width;
        screenHeight = height;
    }

    // ---- Material

    /** Everything behind the tiles. */
    public void ground() {
        if (p.land != null) {
            landscape().draw(canvas);
            return;
        }
        rect(0, 0, screenWidth, screenHeight, 0, down(0, screenHeight, p.ground0, p.ground1));
        float k = screenWidth / 1280f;
        rect(0, 0, screenWidth, screenHeight, 0, around(360 * k, -60 * k, 760 * k, 0x0BFFFFFF, 0x00FFFFFF));
    }

    /** One of the areas that lie on the ground. Only in the coordinates of the screen, because the landscape shines through. */
    public void tile(float x, float y, float w, float h, float radius) {
        shadow(x + 4 * dp, y + 6 * dp, w - 8 * dp, h - 6 * dp, radius, 8, 12, SHADOW);
        shadow(x, y, w, h, radius, 1.5f, 2, CONTACT);
        if (p.land == null) {
            rect(x, y, w, h, radius, down(y, y + h, p.tile0, p.tile1));
        } else {
            canvas.save();
            canvas.clipPath(round(x, y, w, h, radius));
            landscape().drawBlurred(canvas);
            canvas.restore();
            float k = screenHeight / 720f;
            rect(x, y, w, h, radius, down(60 * k, 700 * k, Palette.part(p.land.tint0, 0.58f), Palette.part(p.land.tint1, 0.58f)));
            rect(x, y, w, h, radius, down(y, y + h, new int[]{0x0BFFFFFF, 0x03FFFFFF, 0x00FFFFFF},
                    new float[]{0, Math.min(1, 150 * dp / h), 1}));
        }
        edge(x, y, w, h, radius, 1);
    }

    /** The chosen key. */
    public void key(float x, float y, float w, float h, float radius) {
        key(x, y, w, h, radius, p.key0, p.key1);
    }

    public void key(float x, float y, float w, float h, float radius, int top, int bottom) {
        shadow(x, y, w, h, radius, 4, 5, SHADOW * 0.8f);
        shadow(x, y, w, h, radius, 1, 1, CONTACT);
        rect(x, y, w, h, radius, down(y, y + h, top, bottom));
        edge(x, y, w, h, radius, 1.15f);
    }

    /** An app of the rail or a drawing of one, without its sign. */
    public void app(float x, float y, float size, int top, int bottom) {
        float r = size * 0.235f;
        shadow(x, y, size, size, r, size * 0.05f / dp, size > 40 * dp ? 4 : 2, SHADOW * 0.9f);
        rect(x, y, size, size, r, down(y, y + size, top, bottom));
        frame(x, y, size, size, r, dp, down(y, y + size, new int[]{0x73FFFFFF, 0x14FFFFFF, 0x0DFFFFFF}, new float[]{0, 0.4f, 1}));
    }

    /** A sunken field with nothing in it. */
    public void well(float x, float y, float w, float h, float radius) {
        rect(x, y, w, h, radius, down(y, y + h, p.well0, p.well1));
        wellEdge(x, y, w, h, radius, INNER * 0.7f);
    }

    /** The round field of a dial. */
    public void wellRound(float cx, float cy, float r) {
        rect(cx - r, cy - r, 2 * r, 2 * r, r, down(cy - r, cy + r, p.well0, p.well1));
        wellEdge(cx - r, cy - r, 2 * r, 2 * r, r, INNER);
    }

    /** What makes a field look sunken. Draw it last: it lies over what is in the field. @param depth opacity of the shadow */
    public void wellEdge(float x, float y, float w, float h, float radius, float depth) {
        canvas.save();
        canvas.clipPath(round(x, y, w, h, radius));
        Path around = new Path();
        around.setFillType(Path.FillType.EVEN_ODD);
        float far = 60 * dp;
        around.addRect(x - far, y - far, x + w + far, y + h + far, Path.Direction.CW);
        around.addRoundRect(new RectF(x, y, x + w, y + h), radius, radius, Path.Direction.CW);
        around.offset(0, 3 * dp);
        canvas.drawPath(around, blurred(5, depth));
        canvas.restore();
        lip(x, y, w, h, radius);
    }

    /** The light on the edge around a sunken field. */
    public void lip(float x, float y, float w, float h, float radius) {
        frame(x - dp, y - dp, w + 2 * dp, h + 2 * dp, radius + dp, dp, down(y - dp, y + h + dp,
                new int[]{0x4D000000, 0x0A888888, 0x17FFFFFF}, new float[]{0, 0.5f, 1}));
    }

    /** A raised ring or knob. */
    public void disc(float cx, float cy, float r) {
        raised(cx - r, cy - r, 2 * r, 2 * r, r, 10, 12);
    }

    /** The same with straight sides, and low over its tile. */
    public void raised(float x, float y, float w, float h, float radius) {
        raised(x, y, w, h, radius, 7, 8);
    }

    private void raised(float x, float y, float w, float h, float radius, float down, float sigma) {
        shadow(x, y, w, h, radius, down, sigma, SHADOW * 1.1f);
        shadow(x, y, w, h, radius, 1.5f, 2, CONTACT);
        rect(x, y, w, h, radius, down(y, y + h, p.ring0, p.ring1));
        edge(x, y, w, h, radius, 1.3f);
    }

    /** Behind a sign that is no key by its look: all apps, back. */
    public void soft(float x, float y, float w, float h) {
        rect(x, y, w, h, 14 * dp, p.soft);
    }

    /** Between two parts of a tile. */
    public void across(float x, float y, float w) {
        rect(x, y, w, Math.max(1, dp), 0, 0x17FFFFFF);
    }

    public void upright(float x, float y, float h) {
        rect(x, y, Math.max(1, dp), h, 0, 0x17FFFFFF);
    }

    /** The light from above on the edge. @param strength 1 for a tile */
    public void edge(float x, float y, float w, float h, float radius, float strength) {
        int[] colors = {white(0.2f * strength), white(0.075f * strength), white(0.0525f * strength)};
        frame(x, y, w, h, radius, dp, down(y, y + h, colors, new float[]{0, Math.min(0.4f, 22 * dp / h), 1}));
    }

    /**
     * @param down    how far below its thing the shadow lies, in dp
     * @param sigma   how soft it is, in dp
     */
    public void shadow(float x, float y, float w, float h, float radius, float down, float sigma, float opacity) {
        if (w <= 0 || h <= 0) return;
        box.set(x, y + down * dp, x + w, y + h + down * dp);
        canvas.drawRoundRect(box, radius, radius, blurred(sigma, opacity));
    }

    /** The shadow of any shape. */
    public void shadow(Path path, float down, float sigma, float opacity) {
        canvas.save();
        canvas.translate(0, down * dp);
        canvas.drawPath(path, blurred(sigma, opacity));
        canvas.restore();
    }

    // ---- Plain shapes

    public void rect(float x, float y, float w, float h, float radius, int color) {
        canvas.drawRoundRect(place(x, y, w, h), radius, radius, fill(color));
    }

    public void rect(float x, float y, float w, float h, float radius, Shader shader) {
        canvas.drawRoundRect(place(x, y, w, h), radius, radius, fill(shader));
    }

    /** A line of this width just inside the edge. */
    public void frame(float x, float y, float w, float h, float radius, float width, Shader shader) {
        float in = width / 2;
        canvas.drawRoundRect(place(x + in, y + in, w - width, h - width), radius - in, radius - in, pen(width, shader));
    }

    public void frame(float x, float y, float w, float h, float radius, float width, int color) {
        float in = width / 2;
        canvas.drawRoundRect(place(x + in, y + in, w - width, h - width), radius - in, radius - in, pen(width, color));
    }

    public void circle(float cx, float cy, float r, int color) {
        canvas.drawCircle(cx, cy, r, fill(color));
    }

    public void circle(float cx, float cy, float r, Shader shader) {
        canvas.drawCircle(cx, cy, r, fill(shader));
    }

    /** A circle as a line. */
    public void ring(float cx, float cy, float r, float width, int color) {
        canvas.drawCircle(cx, cy, r, pen(width, color));
    }

    public void ring(float cx, float cy, float r, float width, Shader shader) {
        canvas.drawCircle(cx, cy, r, pen(width, shader));
    }

    public void fill(Path path, int color) {
        canvas.drawPath(path, fill(color));
    }

    public void fill(Path path, Shader shader) {
        canvas.drawPath(path, fill(shader));
    }

    /** With round ends and corners. */
    public void line(Path path, float width, int color) {
        canvas.drawPath(path, pen(width, color));
    }

    public void line(Path path, float width, Shader shader) {
        canvas.drawPath(path, pen(width, shader));
    }

    /** A lit part of a ring or a bar: lighter at its upper end. */
    public void lit(Path path, float width) {
        lit(path, width, p.lit0, p.lit1);
    }

    public void lit(Path path, float width, int top, int bottom) {
        RectF b = new RectF();
        path.computeBounds(b, true);
        line(path, width, down(b.top, Math.max(b.top + 1, b.bottom), top, bottom));
    }

    // ---- Paints and shaders. The paint is the same object each time: use it at once.

    public Paint fill(int color) {
        clean(Paint.Style.FILL).setColor(color);
        return paint;
    }

    public Paint fill(Shader shader) {
        clean(Paint.Style.FILL).setShader(shader);
        return paint;
    }

    public Paint pen(float width, int color) {
        clean(Paint.Style.STROKE).setColor(color);
        paint.setStrokeWidth(width);
        return paint;
    }

    public Paint pen(float width, Shader shader) {
        clean(Paint.Style.STROKE).setShader(shader);
        paint.setStrokeWidth(width);
        return paint;
    }

    /** Makes dashes of a pen. @param cap ROUND makes a dash longer by its width */
    public static Paint dashed(Paint pen, float on, float off, Paint.Cap cap) {
        pen.setPathEffect(new DashPathEffect(new float[]{on, off}, 0));
        pen.setStrokeCap(cap);
        return pen;
    }

    /** Black and soft. @param sigma as in SVG, in dp; Android counts a radius from which it makes this value */
    public Paint blurred(float sigma, float opacity) {
        clean(Paint.Style.FILL).setColor(Palette.alpha(0, Math.round(255 * Math.min(1, opacity))));
        paint.setMaskFilter(new BlurMaskFilter(Math.max(0.1f, (sigma * dp - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL));
        return paint;
    }

    private Paint clean(Paint.Style style) {
        paint.setStyle(style);
        paint.setColor(0xFF000000);
        paint.setShader(null);
        paint.setMaskFilter(null);
        paint.setPathEffect(null);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        return paint;
    }

    public static Shader down(float top, float bottom, int first, int last) {
        return new LinearGradient(0, top, 0, bottom, first, last, Shader.TileMode.CLAMP);
    }

    public static Shader down(float top, float bottom, int[] colors, float[] places) {
        return new LinearGradient(0, top, 0, bottom, colors, places, Shader.TileMode.CLAMP);
    }

    public static Shader across(float left, float right, int[] colors, float[] places) {
        return new LinearGradient(left, 0, right, 0, colors, places, Shader.TileMode.CLAMP);
    }

    public static Shader around(float cx, float cy, float r, int inner, int outer) {
        return new RadialGradient(cx, cy, r, inner, outer, Shader.TileMode.CLAMP);
    }

    public static Shader around(float cx, float cy, float r, int[] colors, float[] places) {
        return new RadialGradient(cx, cy, r, colors, places, Shader.TileMode.CLAMP);
    }

    public static Path round(float x, float y, float w, float h, float radius) {
        Path out = new Path();
        out.addRoundRect(new RectF(x, y, x + w, y + h), radius, radius, Path.Direction.CW);
        return out;
    }

    private static int white(float opacity) {
        return Palette.alpha(0xFFFFFF, Math.round(255 * Math.min(1, opacity)));
    }

    private RectF place(float x, float y, float w, float h) {
        box.set(x, y, x + w, y + h);
        return box;
    }

    private Landscape landscape() {
        if (landscape == null) landscape = new Landscape(p.land, screenWidth, screenHeight);
        return landscape;
    }
}
