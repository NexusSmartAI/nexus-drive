/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.Symbols;
import com.hadesvault.radar.Watch;
import com.hadesvault.radar.core.Scene;
import com.hadesvault.radar.core.detect.Kind;
import com.hadesvault.radar.core.feature.AlertLevel;
import com.hadesvault.radar.core.source.Place;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** For the pictures of the README: the car from above as the real {@link CarDrawing} draws it, written as SVG. Everything seen is made up. */
public final class CarParts implements Pen {
    private static final AlertLevel NONE = AlertLevel.NONE;
    private static final FontRenderContext EXACT = new FontRenderContext(null, true, true);
    /** The smallest text, as on the player. */
    private static final float LEAST_TEXT = 18;

    private final StringBuilder out = new StringBuilder();
    private final Font font = new Font("Arial", Font.PLAIN, 100);
    private final String name;
    private int ids;

    private CarParts(String name) {
        this.name = name;
    }

    // ---- Pen

    private static String n(double v) {
        String s = String.format(Locale.ROOT, "%.2f", v);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static String color(String key, int argb) {
        int alpha = argb >>> 24;
        String opacity = key.equals("stop-color") ? "stop-opacity" : key + "-opacity";
        return " " + key + "=\"" + String.format("#%06X", argb & 0xFFFFFF) + "\"" + (alpha == 255 ? "" : " " + opacity + "=\"" + n(alpha / 255.0) + "\"");
    }

    private static String look(int color, float width) {
        if (width <= 0) return color("fill", color);
        return " fill=\"none\"" + color("stroke", color) + " stroke-width=\"" + n(width) + "\" stroke-linecap=\"round\" stroke-linejoin=\"round\"";
    }

    private static String polygon(float[] p) {
        StringBuilder s = new StringBuilder("<polygon points=\"");
        for (int i = 0; i < p.length; i += 2) s.append(i == 0 ? "" : " ").append(n(p[i])).append(',').append(n(p[i + 1]));
        return s.append('"').toString();
    }

    @Override
    public void push(float x, float y, float scale, float turn) {
        out.append("<g transform=\"translate(").append(n(x)).append(' ').append(n(y)).append(')')
                .append(turn == 0 ? "" : " rotate(" + n(turn) + ")").append(String.format(Locale.ROOT, " scale(%.4f)\">", scale));
    }

    @Override
    public void pop() {
        out.append("</g>\n");
    }

    @Override
    public void fill(Shape s, int color) {
        stroke(s, color, 0);
    }

    @Override
    public void stroke(Shape s, int color, float width) {
        out.append("<path d=\"").append(s.path).append('"').append(look(color, width)).append("/>");
    }

    @Override
    public void circle(float x, float y, float r, int color, float width) {
        out.append("<circle cx=\"").append(n(x)).append("\" cy=\"").append(n(y)).append("\" r=\"").append(n(r)).append('"')
                .append(look(color, width)).append("/>\n");
    }

    @Override
    public void box(float l, float t, float r, float b, float round, int color, float width) {
        out.append("<rect x=\"").append(n(l)).append("\" y=\"").append(n(t)).append("\" width=\"").append(n(r - l)).append("\" height=\"")
                .append(n(b - t)).append("\" rx=\"").append(n(round)).append('"').append(look(color, width)).append("/>\n");
    }

    @Override
    public void area(float[] corners, int color, float width) {
        out.append(polygon(corners)).append(look(color, width)).append("/>\n");
    }

    @Override
    public void glow(float[] corners, float x, float y, float radius, int near, int far) {
        String id = name + ids++;
        out.append("<radialGradient id=\"").append(id).append("\" gradientUnits=\"userSpaceOnUse\" cx=\"").append(n(x)).append("\" cy=\"").append(n(y))
                .append("\" r=\"").append(n(radius)).append("\"><stop offset=\".1\"").append(color("stop-color", near))
                .append("/><stop offset=\"1\"").append(color("stop-color", far)).append("/></radialGradient>");
        out.append(polygon(corners)).append(" fill=\"url(#").append(id).append(")\"/>\n");
    }

    @Override
    public void hatch(float[] corners, float gap, int color, float width) {
        String id = name + ids++;
        out.append("<pattern id=\"").append(id).append("\" width=\"").append(n(gap)).append("\" height=\"").append(n(gap))
                .append("\" patternUnits=\"userSpaceOnUse\" patternTransform=\"rotate(45)\"><path d=\"M0 0V").append(n(gap)).append('"')
                .append(color("stroke", color)).append(" stroke-width=\"").append(n(2 * width)).append("\"/></pattern>");
        out.append(polygon(corners)).append(" fill=\"url(#").append(id).append(")\"/>\n");
    }

    @Override
    public void lane(float x, float top, float bottom, int color, float width) {
        out.append("<path d=\"M").append(n(x)).append(' ').append(n(top)).append(" V").append(n(bottom)).append("\" fill=\"none\"")
                .append(color("stroke", color)).append(" stroke-width=\"").append(n(width)).append("\" stroke-dasharray=\"56 40\"/>\n");
    }

    @Override
    public void text(String s, float left, float middle, float size, int color) {
        out.append("<text x=\"").append(n(left)).append("\" y=\"").append(n(middle + size * .3415)).append("\" font-size=\"").append(n(size))
                .append("\" font-weight=\"500\"").append(color("fill", color)).append('>').append(s.replace("&", "&amp;").replace("<", "&lt;")).append("</text>\n");
    }

    @Override
    public float textWidth(String s, float size) {
        return (float) font.getStringBounds(s, EXACT).getWidth() * size / 100 * 1.02f;
    }

    @Override
    public void symbol(int symbol, float left, float top, float size) {
        // The drawing uses none now. The pages put them in from the drawables, see scenes.py.
        String file = symbol == Symbols.MOVED ? "moved" : PictureWords.file(Kind.values()[symbol]);
        out.append("<!--symbol ").append(file).append(' ').append(n(left)).append(' ').append(n(top)).append(' ').append(n(size)).append("-->\n");
    }

    // ---- What Radar sees in the examples

    /** Kind, level, and the box as shares of the picture: left, top, right, bottom. */
    private static Scene scene(Object... v) {
        Scene s = new Scene();
        for (int i = 0; i < v.length; i += 6) {
            int at = s.count++;
            s.ids[at] = at;
            s.kinds[at] = (Kind) v[i];
            s.levels[at] = (AlertLevel) v[i + 1];
            for (int k = 0; k < 4; k++) s.boxes[at * 4 + k] = ((Number) v[i + 2 + k]).floatValue();
        }
        return s;
    }

    private static CarState.Camera sees(Place p, Scene s, AlertLevel level) {
        return new CarState.Camera("cam:" + p, p, true, Watch.YES, s, level, false);
    }

    private static CarState.Camera dark(Place p) {
        return new CarState.Camera("cam:" + p, p, false, Watch.NOT, null, NONE, false);
    }

    private static Map<String, CarState> examples(PictureWords words) {
        Scene ahead = scene(Kind.CAR, NONE, .38, .3, .56, .55, Kind.PERSON, NONE, .8, .35, .87, .62);
        Scene left = scene(Kind.VEHICLE, NONE, .1, .3, .55, .7);
        Scene right = scene(Kind.MOTORCYCLE, NONE, .35, .35, .55, .7);
        Scene behind = scene(Kind.VEHICLE, NONE, .42, .35, .62, .62);
        Scene person = scene(Kind.PERSON, AlertLevel.WARNING, .5, .25, .62, .66);
        CarState.Say quiet = CarState.Say.NOTHING;
        String at = words.get("alert_at", words.kind(Kind.PERSON), words.get("place_front"));
        CarState.Say careful = new CarState.Say(AlertLevel.WARNING, words.get("alert_warning", at), at, "", "");
        Map<String, CarState> all = new LinkedHashMap<>();
        all.put("found", new CarState(Arrays.asList(sees(Place.FRONT, ahead, NONE), sees(Place.LEFT, left, NONE),
                sees(Place.RIGHT, right, NONE), sees(Place.REAR, behind, NONE)), quiet));
        all.put("partly", new CarState(Arrays.asList(dark(Place.FRONT), sees(Place.LEFT, left, NONE),
                sees(Place.RIGHT, right, NONE), sees(Place.REAR, behind, NONE)), quiet));
        all.put("warning", new CarState(Arrays.asList(sees(Place.FRONT, person, AlertLevel.WARNING), sees(Place.LEFT, left, NONE),
                dark(Place.RIGHT), sees(Place.REAR, behind, NONE)), careful));
        return all;
    }

    /** As {@link CarPainter} makes them. */
    private static CarDrawing.Texts texts(PictureWords words) {
        String[][] sides = new String[Watch.values().length][];
        String[] brief = new String[sides.length];
        for (Watch w : Watch.values()) {
            if (w == Watch.YES) continue;
            String key = w.name().toLowerCase(Locale.ROOT);
            sides[w.ordinal()] = new String[Place.values().length];
            brief[w.ordinal()] = words.get("watch_" + key);
            for (Place p : Place.values()) {
                String s = words.get("side_" + key, words.get("place_" + p.name().toLowerCase(Locale.ROOT)));
                sides[w.ordinal()][p.ordinal()] = Character.toUpperCase(s.charAt(0)) + s.substring(1);
            }
        }
        String[] kinds = new String[Kind.values().length];
        for (Kind k : Kind.values()) kinds[k.ordinal()] = words.kind(k);
        return new CarDrawing.Texts(sides, brief, kinds, words.get("car_aid"), words.get("car_aid_brief"), words.get("car_moved"));
    }

    /** The folder res/values, the folder for the parts, then width and height of each surface. */
    public static void main(String[] a) throws Exception {
        PictureWords words = new PictureWords(new File(a[0]));
        List<Path> written = new ArrayList<>();
        for (Map.Entry<String, CarState> e : examples(words).entrySet()) {
            for (int i = 2; i < a.length; i += 2) {
                int w = Integer.parseInt(a[i]);
                int h = Integer.parseInt(a[i + 1]);
                CarParts pen = new CarParts(e.getKey() + w + "x");
                Stage stage = new Stage(w, h, LEAST_TEXT, true);
                Things things = new Things();
                things.update(e.getValue(), stage, 0);
                CarDrawing drawing = new CarDrawing(texts(words));
                drawing.ground(pen, stage, e.getValue());
                drawing.live(pen, stage, e.getValue(), things);
                written.add(Files.write(Paths.get(a[1], e.getKey() + "-" + w + "x" + h + ".part"), pen.out.toString().getBytes(StandardCharsets.UTF_8)));
            }
        }
        System.out.println(written.size() + " parts");
    }
}
