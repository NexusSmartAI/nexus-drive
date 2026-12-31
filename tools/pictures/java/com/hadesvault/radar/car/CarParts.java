/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.Watch;
import com.hadesvault.radar.core.source.Place;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;

/**
 * For the pictures of the README: the car from above as the real {@link CarDrawing} draws it, written as SVG by the pen of the
 * tests of Radar. Everything seen is made up.
 */
public final class CarParts {
    /** The smallest text, as on the player. */
    private static final float LEAST_TEXT = 18;

    private CarParts() {
    }

    /** As {@link CarPainter} makes them. */
    private static CarDrawing.Texts texts(PictureWords words) {
        String[] watch = new String[Watch.values().length];
        String[] above = new String[watch.length];
        for (Watch w : Watch.values()) {
            if (w == Watch.YES) continue;
            String key = w.name().toLowerCase(Locale.ROOT);
            watch[w.ordinal()] = words.get("watch_" + key);
            String s = words.get("side_" + key, words.get("place_top"));
            above[w.ordinal()] = Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
        return new CarDrawing.Texts(watch, above, words.get("car_aid"), words.get("car_aid_brief"), words.get("car_moved"),
                words.get("car_seen"), words.get("car_expected"), words.get("car_not_sure"), words.get("car_last_look"));
    }

    private static String draw(CarDrawing.Texts texts, CarState state, int w, int h) {
        Stage stage = new Stage(w, h, LEAST_TEXT, true, new Stage.Choice().of(state.drive.back, state.drive.kmh, Examples.NOW));
        Placed things = new Placed();
        // Twice, so that everything has come to its place.
        things.update(state, stage, Examples.NOW - 2000);
        things.update(state, stage, Examples.NOW);
        Ring ring = new Ring();
        ring.update(state, Examples.NOW);
        return SvgPen.whole(new CarDrawing(texts, new Figures(SvgPen::make, Runnable::run, () -> { })), stage, state, things, ring, p -> p).parts();
    }

    /** The folder res/values, the folder for the parts, then width and height of each surface. */
    public static void main(String[] a) throws Exception {
        PictureWords words = new PictureWords(new File(a[0]));
        CarDrawing.Texts texts = texts(words);
        Font font = new Font("Arial", Font.PLAIN, 100);
        FontRenderContext exact = new FontRenderContext(null, true, true);
        // The letters of the pages are a little wider than those of Java.
        SvgPen.letters = s -> font.getStringBounds(s, exact).getWidth() / 100 * 1.02;
        int written = 0;
        for (Map.Entry<String, CarState> e : Examples.all(words).entrySet()) {
            for (int i = 2; i < a.length; i += 2) {
                int w = Integer.parseInt(a[i]);
                int h = Integer.parseInt(a[i + 1]);
                Files.write(Paths.get(a[1], e.getKey() + "-" + w + "x" + h + ".part"), draw(texts, e.getValue(), w, h).getBytes(StandardCharsets.UTF_8));
                written++;
            }
        }
        System.out.println(written + " parts");
    }
}
