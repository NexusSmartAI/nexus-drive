/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;

import java.util.EnumSet;

/** For the pictures of the README: the places of the real planner and the real colours, as JSON. */
public final class HomeNumbers {
    /** The floating window of a common 360 app, see docs/360-WINDOW.md. */
    private static final int WINDOW_WIDE = 364;
    private static final int WINDOW_HIGH = 486;

    private HomeNumbers() {
    }

    private static String box(HomePlan.Box b, int x, int y) {
        return "[" + (b.left + x) + "," + (b.top + y) + "," + b.width + "," + b.height + "]";
    }

    private static String plan(int width, int height, boolean window) {
        HomePlan p = HomePlan.of(width, height, 1, EnumSet.allOf(HomePlan.Place.class), false, window ? WINDOW_WIDE : 0, window ? WINDOW_HIGH : 0);
        StringBuilder s = new StringBuilder("{\"strip\":").append(box(p.strip, 0, 0)).append(",\"dock\":").append(box(p.dock, 0, 0));
        for (HomePlan.Place x : HomePlan.Place.values()) {
            s.append(",\"").append(x).append("\":").append(box(p.box(x), p.content.left, p.content.top));
        }
        return s.append("}").toString();
    }

    private static String color(String name, int argb) {
        return "\"" + name + "\":\"" + String.format("#%06X", argb & 0xFFFFFF) + "\"";
    }

    private static String colors(Theme theme) {
        Palette p = Palette.of(theme);
        return "{" + String.join(",", color("background", p.background), color("surface", p.surface), color("raised", p.raised),
                color("text", p.text), color("dim", p.textDim), color("line", p.line), color("accent", p.accent),
                color("onAccent", p.onAccent), color("warning", p.warning), color("danger", p.danger)) + "}";
    }

    /** Width and height of the screen. */
    public static void main(String[] a) {
        int width = Integer.parseInt(a[0]);
        int height = Integer.parseInt(a[1]);
        System.out.println("{\"window\":" + plan(width, height, true) + ",\"plain\":" + plan(width, height, false)
                + ",\"dark\":" + colors(Theme.GRAPHITE) + "}");
    }
}
