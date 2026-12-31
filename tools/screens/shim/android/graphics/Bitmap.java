/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.graphics;

import java.awt.image.BufferedImage;

public final class Bitmap {
    public enum Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888, RGBA_F16, HARDWARE }

    public enum CompressFormat { JPEG, PNG, WEBP }

    final BufferedImage image;
    private boolean alpha = true;

    Bitmap(BufferedImage image) {
        this.image = image;
    }

    /** For the tool. */
    public static Bitmap of(BufferedImage i) {
        BufferedImage b = new BufferedImage(i.getWidth(), i.getHeight(), BufferedImage.TYPE_INT_ARGB);
        b.createGraphics().drawImage(i, 0, 0, null);
        return new Bitmap(b);
    }

    public BufferedImage image() {
        return image;
    }

    public static Bitmap createBitmap(int w, int h, Config c) {
        if (w <= 0 || h <= 0) throw new IllegalArgumentException("width and height must be > 0");
        return new Bitmap(new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB));
    }

    public static Bitmap createBitmap(int[] colors, int w, int h, Config c) {
        Bitmap b = createBitmap(w, h, c);
        b.setPixels(colors, 0, w, 0, 0, w, h);
        return b;
    }

    public static Bitmap createBitmap(Bitmap from, int x, int y, int w, int h) {
        Bitmap b = createBitmap(w, h, Config.ARGB_8888);
        b.image.createGraphics().drawImage(from.image, -x, -y, null);
        return b;
    }

    public static Bitmap createScaledBitmap(Bitmap from, int w, int h, boolean smooth) {
        Bitmap b = createBitmap(w, h, Config.ARGB_8888);
        new Canvas(b).drawBitmap(from, null, new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        return b;
    }

    public Bitmap copy(Config c, boolean mutable) {
        Bitmap b = createBitmap(this, 0, 0, getWidth(), getHeight());
        b.alpha = alpha;
        return b;
    }

    public int getWidth() {
        return image.getWidth();
    }

    public int getHeight() {
        return image.getHeight();
    }

    public Config getConfig() {
        return Config.ARGB_8888;
    }

    public int getByteCount() {
        return getWidth() * getHeight() * 4;
    }

    public int getAllocationByteCount() {
        return getByteCount();
    }

    public void setHasAlpha(boolean on) {
        alpha = on;
    }

    public boolean hasAlpha() {
        return alpha;
    }

    public boolean isMutable() {
        return true;
    }

    public void eraseColor(int c) {
        for (int y = 0; y < getHeight(); y++) for (int x = 0; x < getWidth(); x++) image.setRGB(x, y, c);
    }

    public int getPixel(int x, int y) {
        return image.getRGB(x, y);
    }

    public void setPixel(int x, int y, int c) {
        image.setRGB(x, y, c);
    }

    public void getPixels(int[] out, int from, int stride, int x, int y, int w, int h) {
        image.getRGB(x, y, w, h, out, from, stride);
    }

    public void setPixels(int[] in, int from, int stride, int x, int y, int w, int h) {
        image.setRGB(x, y, w, h, in, from, stride);
    }
}
