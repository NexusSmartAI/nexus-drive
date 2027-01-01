/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Shapes;

import java.util.List;

/**
 * The key of the rail for CarPlay and Android Auto. It is there besides the card of the phone, because an open 360 window lies
 * over that card and takes the finger.
 */
final class PhoneKey {
    private static final int TOP = 0xFF5CC3D0;
    private static final int BOTTOM = 0xFF2B8FA3;

    private PhoneKey() {
    }

    /**
     * @param favourites an app that is there already needs no second key
     * @param chosen     component name from the settings, or "". Only this one counts then, as for the card: when it has been
     *                   removed the card asks for another choice
     * @param known      package names, the best one first
     * @return null for no key
     */
    static AppEntry app(List<AppEntry> apps, List<AppEntry> favourites, String chosen, List<String> known) {
        AppEntry found = null;
        for (AppEntry a : apps) {
            if (a.component.equals(chosen)) found = a;
        }
        for (int i = 0; i < known.size() && found == null && chosen.isEmpty(); i++) {
            for (AppEntry a : apps) {
                if (found == null && a.packageName.equals(known.get(i))) found = a;
            }
        }
        for (AppEntry a : favourites) {
            if (found != null && a.component.equals(found.component)) return null;
        }
        return found;
    }

    /** A steering wheel on a whole square: RailIcon gives it round corners and its shadow. @param size in pixels */
    static Bitmap picture(Palette p, int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Material m = new Material(new Canvas(b), p, size / 54f, size, size);
        m.canvas.drawPaint(m.fill(Material.down(0, size, TOP, BOTTOM)));
        m.canvas.translate(size / 2f, size / 2f);
        m.canvas.scale(size / 40f, size / 40f);
        m.ring(0, 0, 9, 2.3f, 0xFFFFFFFF);
        m.line(Shapes.path("M-8.6-1.6Q0-5 8.6-1.6M-1.6 2.500L-3 8.200M1.600 2.500L3 8.200"), 2.2f, 0xFFFFFFFF);
        m.circle(0, 0, 2.9f, 0xFFFFFFFF);
        return b;
    }
}
