/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.Path;
import android.graphics.RectF;

/**
 * Makes a Path from the text form that SVG uses, so that a drawing can stand in the code as it was drawn. It knows M, L, H,
 * V, C, Q, A and Z, large and small. Our own texts only: a wrong one is a fault of the code and throws.
 */
public final class Shapes {
    private final String text;
    private int at;

    private Shapes(String text) {
        this.text = text;
    }

    public static Path path(String text) {
        Path out = new Path();
        new Shapes(text).read(out);
        return out;
    }

    /** A part of a circle. Angles in degrees, 0 is up, clockwise. */
    public static Path arc(float x, float y, float radius, float from, float to) {
        Path p = new Path();
        p.addArc(new RectF(x - radius, y - radius, x + radius, y + radius), from - 90, to - from);
        return p;
    }

    /** The same as a slice, with its tip in the middle of the circle. */
    public static Path slice(float x, float y, float radius, float from, float to) {
        Path p = new Path();
        p.moveTo(x, y);
        p.arcTo(new RectF(x - radius, y - radius, x + radius, y + radius), from - 90, to - from, false);
        p.close();
        return p;
    }

    private void read(Path out) {
        float x = 0;
        float y = 0;
        float startX = 0;
        float startY = 0;
        // The second point of the curve before, which S goes on from.
        float handX = 0;
        float handY = 0;
        char command = 0;
        char before;
        while (skip()) {
            char c = text.charAt(at);
            before = Character.toUpperCase(command);
            if (Character.isLetter(c)) {
                command = c;
                at++;
            } else if (command == 'M') {
                command = 'L';
            } else if (command == 'm') {
                command = 'l';
            }
            boolean near = Character.isLowerCase(command);
            float dx = near ? x : 0;
            float dy = near ? y : 0;
            switch (Character.toUpperCase(command)) {
                case 'M':
                    startX = x = dx + number();
                    startY = y = dy + number();
                    out.moveTo(x, y);
                    break;
                case 'L':
                    x = dx + number();
                    y = dy + number();
                    out.lineTo(x, y);
                    break;
                case 'H':
                    x = dx + number();
                    out.lineTo(x, y);
                    break;
                case 'V':
                    y = dy + number();
                    out.lineTo(x, y);
                    break;
                case 'C':
                case 'S': {
                    boolean smooth = Character.toUpperCase(command) == 'S';
                    boolean after = before == 'C' || before == 'S';
                    float ax = !smooth ? dx + number() : after ? 2 * x - handX : x;
                    float ay = !smooth ? dy + number() : after ? 2 * y - handY : y;
                    float bx = dx + number();
                    float by = dy + number();
                    handX = bx;
                    handY = by;
                    x = dx + number();
                    y = dy + number();
                    out.cubicTo(ax, ay, bx, by, x, y);
                    break;
                }
                case 'Q': {
                    float ax = dx + number();
                    float ay = dy + number();
                    x = dx + number();
                    y = dy + number();
                    out.quadTo(ax, ay, x, y);
                    break;
                }
                case 'A': {
                    float rx = number();
                    float ry = number();
                    number();
                    boolean large = flag();
                    boolean sweep = flag();
                    float toX = dx + number();
                    float toY = dy + number();
                    arcTo(out, x, y, rx, ry, large, sweep, toX, toY);
                    x = toX;
                    y = toY;
                    break;
                }
                case 'Z':
                    out.close();
                    x = startX;
                    y = startY;
                    break;
                default:
                    throw new IllegalArgumentException("path at " + at + ": " + text);
            }
        }
    }

    /** From the two ends to middle and angles, as the SVG standard explains it (F.6.5), without a turn of the ellipse. */
    private static void arcTo(Path out, float x0, float y0, float rx, float ry, boolean large, boolean sweep, float x1,
            float y1) {
        if (x0 == x1 && y0 == y1) return;
        double hx = (x0 - x1) / 2.0;
        double hy = (y0 - y1) / 2.0;
        double grow = Math.sqrt(hx * hx / (rx * rx) + hy * hy / (ry * ry));
        double a = grow > 1 ? rx * grow : rx;
        double b = grow > 1 ? ry * grow : ry;
        double q = a * a * hy * hy + b * b * hx * hx;
        double k = Math.sqrt(Math.max(0, (a * a * b * b - q) / q)) * (large == sweep ? -1 : 1);
        double cx = k * a * hy / b;
        double cy = -k * b * hx / a;
        double from = Math.atan2((hy - cy) / b, (hx - cx) / a);
        double turn = Math.atan2((-hy - cy) / b, (-hx - cx) / a) - from;
        if (sweep && turn < 0) turn += 2 * Math.PI;
        if (!sweep && turn > 0) turn -= 2 * Math.PI;
        double mx = cx + (x0 + x1) / 2.0;
        double my = cy + (y0 + y1) / 2.0;
        out.arcTo(new RectF((float) (mx - a), (float) (my - b), (float) (mx + a), (float) (my + b)),
                (float) Math.toDegrees(from), (float) Math.toDegrees(turn), false);
    }

    /** Moves to the next command or number. @return false at the end */
    private boolean skip() {
        while (at < text.length() && (text.charAt(at) == ' ' || text.charAt(at) == ',')) at++;
        return at < text.length();
    }

    private boolean flag() {
        skip();
        return text.charAt(at++) == '1';
    }

    private float number() {
        skip();
        int from = at;
        boolean point = false;
        if (at < text.length() && text.charAt(at) == '-') at++;
        while (at < text.length()) {
            char c = text.charAt(at);
            if (c == '.' && !point) point = true;
            else if (c < '0' || c > '9') break;
            at++;
        }
        return Float.parseFloat(text.substring(from, at));
    }
}
