/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * The drawings on the tiles of the settings, in the colours of one theme. A picture behind a screen draws them with into().
 * As a Drawable each is painted once into a bitmap of its own size, because of its soft shadows, and then only copied.
 */
public final class TileArt extends Drawable {
    private interface Drawing {
        /** 0,0 is the middle, and one unit is one dp of a tile 305 wide. */
        void draw(Material m);
    }

    private static final int BLACK = 0xFF0E0E10;
    private static final int GLASS0 = 0xFF34414F;
    private static final int GLASS1 = 0xFF17191F;

    private final Palette palette;
    private final float dp;
    private final int width;
    private final int height;
    private final Drawing drawing;
    private Bitmap bitmap;

    private TileArt(Context c, Palette p, int width, int height, Drawing drawing) {
        this(p, c.getResources().getDisplayMetrics().density, width, height, drawing);
    }

    private TileArt(Palette p, float dp, int width, int height, Drawing drawing) {
        palette = p;
        this.dp = dp;
        this.width = width;
        this.height = height;
        this.drawing = drawing;
    }

    // ---- The drawings

    /** The player with its videos, an arrow, and a stick. For a tile of two columns. */
    public static TileArt copyToUsb(Context c, Palette p) {
        return new TileArt(c, p, 500, 150, TileArt::usb);
    }

    /** A phone that gives its internet to the player. */
    public static TileArt internet(Context c, Palette p) {
        return new TileArt(c, p, 240, 146, TileArt::phoneAndPlayer);
    }

    public static TileArt myApps(Context c, Palette p) {
        return new TileArt(c, p, 220, 146, TileArt::apps);
    }

    public static TileArt playerSettings(Context c, Palette p) {
        return new TileArt(c, p, 230, 146, TileArt::sliders);
    }

    /** The answers "on" and "off" of a sound. @param chosen decides about the colour */
    public static TileArt sound(Context c, Palette p, boolean on, boolean chosen) {
        return new TileArt(c, p, 84, 64, m -> {
            int color = color(p, chosen);
            Path speaker = Shapes.path("M-32-10h13l16-14v48l-16-14h-13z");
            m.fill(speaker, color);
            m.line(speaker, 5, color);
            if (on) m.line(Shapes.path("M11-12a18 18 0 0 1 0 24M22-23a34 34 0 0 1 0 46"), 5.5f, color);
            else m.line(Shapes.path("M14-9l18 18M32-9l-18 18"), 5, color);
        });
    }

    /** A video camera, for "recording is on". */
    public static TileArt record(Context c, Palette p, boolean chosen) {
        return new TileArt(c, p, 84, 64, m -> {
            int color = color(p, chosen);
            m.rect(-36, -22, 48, 44, 11, color);
            Path lens = Shapes.path("M18-6L35-17V17L18 6z");
            m.fill(lens, color);
            m.line(lens, 4, color);
        });
    }

    public static TileArt pause(Context c, Palette p, boolean chosen) {
        return new TileArt(c, p, 84, 64, m -> {
            m.rect(-16, -21, 11, 42, 3.5f, color(p, chosen));
            m.rect(5, -21, 11, 42, 3.5f, color(p, chosen));
        });
    }

    private static int color(Palette p, boolean chosen) {
        return chosen ? p.accentText : p.textDim;
    }

    private static void usb(Material m) {
        Palette p = m.p;
        m.shadow(-229, -54, 184, 108, 18, 8, 8, 0.4f);
        m.rect(-229, -54, 184, 108, 18, Material.down(-54, 54, p.rim0, p.rim1));
        m.frame(-229, -54, 184, 108, 18, 1, 0x99FFFFFF);
        m.rect(-219, -44, 164, 88, 10, Material.down(-44, 44, 0xFF101012, 0xFF1C1C1F));
        for (int i = 0; i < 6; i++) road(m, -212 + i % 3 * 51, -38 + i / 3 * 39);
        m.line(Shapes.path("M-15 0H27M13-17L30 0l-17 17"), 6, p.accent);
        m.rect(183, -23, 48, 46, 5, Material.down(-23, 23, p.plug0, p.plug1));
        m.rect(206, -12, 12, 8, 2, 0xFF3A3A3E);
        m.rect(206, 5, 12, 8, 2, 0xFF3A3A3E);
        m.shadow(63, -38, 124, 76, 16, 8, 8, 0.4f);
        m.rect(63, -38, 124, 76, 16, Material.down(-38, 38, p.stick0, p.stick1));
        m.frame(63, -38, 124, 76, 16, 1, 0x33FFFFFF);
        m.rect(81, -4, 44, 8, 4, Material.down(-4, 4, p.lit0, p.lit1));
    }

    /** One small picture of a video. */
    private static void road(Material m, float x, float y) {
        m.canvas.save();
        m.canvas.clipPath(Material.round(x, y, 48, 37, 5));
        m.rect(x, y, 48, 37, 0, Material.down(y, y + 37, 0xFF5C95D6, 0xFFA9C8E8));
        m.rect(x, y + 17, 48, 20, 0, 0xFF4C5058);
        m.canvas.translate(x, y);
        m.fill(Shapes.path("M21 17h6l17 20h-40z"), 0xFF2C2D31);
        m.line(Shapes.path("M24 21v4M24 30v5"), 1.8f, 0xFFE8E8EC);
        m.canvas.restore();
    }

    private static void phoneAndPlayer(Material m) {
        Palette p = m.p;
        device(m, -106, -58, 62, 116, 15);
        m.rect(-98, -50, 46, 100, 7, Material.down(-50, 50, GLASS0, GLASS1));
        at(m, -75, 2, 1.3f, () -> {
            m.line(Shapes.path("M-9.5-3.5a14 14 0 0 1 19 0M-6 1a9 9 0 0 1 12 0"), 2, p.accentText);
            m.circle(0, 5.6f, 2, p.accentText);
        });
        m.line(Shapes.path("M-28-14a22 22 0 0 1 0 28M-13-28a42 42 0 0 1 0 56"), 5.5f, p.accent);
        device(m, 14, -36, 100, 66, 11);
        m.rect(22, -28, 84, 50, 5, Material.down(-28, 22, GLASS0, GLASS1));
        m.ring(64, -3, 13, 2.2f, p.accentText);
        m.line(Shapes.path("M51-3h26M64-16c-8 8-8 18 0 26M64-16c8 8 8 18 0 26"), 2, p.accentText);
        m.rect(48, 36, 32, 7, 3.5f, p.hub0);
    }

    private static void device(Material m, float x, float y, float w, float h, float radius) {
        m.shadow(x, y, w, h, radius, 6, 8, 0.4f);
        m.rect(x, y, w, h, radius, Material.down(y, y + h, m.p.metal0, m.p.metal1));
        m.frame(x, y, w, h, radius, 1, 0x4DFFFFFF);
        m.rect(x + 4, y + 4, w - 8, h - 8, radius - 4, BLACK);
    }

    /** Four apps by their purpose and the place for one more. No signs of real apps. */
    private static void apps(Material m) {
        int white = 0xFFFFFFFF;
        app(m, -70, -35, 0xFFF28AAE, 0xFFD9517F, () -> {
            m.line(Shapes.path("M-1.5 5.5V-9C0-5.5 6.5-5.5 5.5 1"), 2.4f, white);
            m.canvas.drawOval(new RectF(-8.6f, 2.6f, -0.8f, 9), m.fill(white));
        });
        app(m, 0, -35, 0xFF5FB0FF, 0xFF2C7BE5, () -> {
            Path message = Shapes.path("M-7-8.5H7a3 3 0 0 1 3 3V3a3 3 0 0 1-3 3H1.5L-3.5 10V6H-7a3 3 0 0 1-3-3V-5.5a3 3 0 0 1 3-3z"
                    + "M-5.5-4.2a1 1 0 0 0 0 2H5.5a1 1 0 0 0 0-2zM-5.5 0a1 1 0 0 0 0 2H1.5a1 1 0 0 0 0-2z");
            message.setFillType(Path.FillType.EVEN_ODD);
            m.fill(message, white);
        });
        app(m, 70, -35, 0xFF62D08A, 0xFF2FA45C, () -> {
            Path call = Shapes.path("M-6.5-9.5c-3 1-4 4-2 8.5s6 8.5 10.5 10.5c4 1.5 6.5-1 7-3.5l-5-4-3 2c-3-1-5-4-6-6.5l3-2.5z");
            m.fill(call, white);
            m.line(call, 1, white);
        });
        app(m, -70, 35, 0xFF8E9099, 0xFF5F6169, () -> {
            m.line(Shapes.path("M-7.8 6.5a10 10 0 1 1 15.6 0M0 1.5l4.5-5.5"), 2.3f, white);
            m.circle(0, 1.5f, 2.2f, white);
        });
        Paint dashes = m.pen(2, m.p.faint);
        dashes.setStrokeCap(Paint.Cap.BUTT);
        dashes.setPathEffect(new DashPathEffect(new float[]{5, 5.5f}, 0));
        m.canvas.drawRoundRect(new RectF(-28, 7, 28, 63), 13, 13, dashes);
        dashes.setPathEffect(null);
        m.line(Shapes.path("M-9 35H9M0 26V44"), 3.6f, m.p.accent);
    }

    private static void app(Material m, float x, float y, int top, int bottom, Runnable sign) {
        m.app(x - 28, y - 28, 56, top, bottom);
        at(m, x, y, 1.4f, sign);
    }

    private static void sliders(Material m) {
        device(m, -104, -62, 208, 124, 16);
        m.rect(-96, -54, 192, 108, 8, Material.down(-54, 54, m.p.panel0, m.p.panel1));
        slider(m, -28, -22);
        slider(m, 6, 36);
        slider(m, 40, -48);
    }

    private static void slider(Material m, float y, float at) {
        m.rect(-74, y - 4, 148, 8, 4, Material.down(y - 4, y + 4, m.p.well0, m.p.well1));
        m.wellEdge(-74, y - 4, 148, 8, 4, 0.3f);
        m.line(Shapes.path("M-70 " + y + "H" + at), 6, m.p.accent);
        m.shadow(at - 14, y - 14, 28, 28, 14, 3, 2, 0.45f);
        m.circle(at, y, 14, Material.down(y - 14, y + 14, 0xFFFFFFFF, 0xFFDCDDE1));
    }

    private static void at(Material m, float x, float y, float scale, Runnable part) {
        m.canvas.save();
        m.canvas.translate(x, y);
        m.canvas.scale(scale, scale);
        part.run();
        m.canvas.restore();
    }

    // ---- Into a picture, or as a Drawable

    /** Into the picture behind a screen, on any thread. @param scale 1 for a tile 305 dp wide */
    public void into(Material m, float middleX, float middleY, float scale) {
        paint(m.canvas, middleX, middleY, m.dp * scale);
    }

    /** Whether the other one looks the same, so that nothing needs to be drawn again. Only sure for those without a choice. */
    public boolean same(TileArt o) {
        return o != null && drawing == o.drawing && palette == o.palette;
    }

    private void paint(Canvas c, float x, float y, float unit) {
        c.save();
        c.translate(x, y);
        c.scale(unit, unit);
        // The canvas is scaled, also for the shadows, so one dp is one unit here.
        drawing.draw(new Material(c, palette, 1, width, height));
        c.restore();
    }

    @Override
    public int getIntrinsicWidth() {
        return Math.round(width * dp);
    }

    @Override
    public int getIntrinsicHeight() {
        return Math.round(height * dp);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        bitmap = null;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        if (bitmap == null) {
            bitmap = Bitmap.createBitmap(b.width(), b.height(), Bitmap.Config.ARGB_8888);
            paint(new Canvas(bitmap), b.width() / 2f, b.height() / 2f,
                    Math.min(b.width() / (float) width, b.height() / (float) height));
        }
        canvas.drawBitmap(bitmap, b.left, b.top, null);
    }

    @Override
    public void setAlpha(int alpha) {
        // Not needed: a view fades as a whole.
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
        // The colours belong to the theme.
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
