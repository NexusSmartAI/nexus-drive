/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.car;

import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.Symbols;
import com.hadesvault.radar.Watch;
import com.hadesvault.radar.core.Scene;
import com.hadesvault.radar.core.around.AroundThing;
import com.hadesvault.radar.core.around.Lane;
import com.hadesvault.radar.core.around.Places;
import com.hadesvault.radar.core.around.Traffic;
import com.hadesvault.radar.core.around.Way;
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

    /** Made-up things around the car, in metres to the right and ahead, as the engine tells them for cameras that it has measured. */
    private static final class Street implements Places {
        private final List<AroundThing> all = new ArrayList<>();
        private final Scene[] scenes = {new Scene(), new Scene(), new Scene(), new Scene()};
        /** The own car. Only while it stands an oncoming vehicle has an arrow. */
        private final boolean stands;

        Street(boolean stands) {
            this.stands = stands;
        }

        @Override
        public int read(long now, AroundThing[] out) {
            for (int i = 0; i < all.size(); i++) out[i] = all.get(i);
            return all.size();
        }

        @Override
        public long look(long now) {
            return all.size();
        }

        @Override
        public Traffic traffic() {
            return Traffic.LEFT_HAND;
        }

        @Override
        public boolean stands(long now) {
            return stands;
        }

        /** @param x to the right of the own middle, in metres. @param y ahead */
        Street add(Kind kind, double x, double y, Lane lane, Way way) {
            AroundThing t = new AroundThing();
            t.kind(kind);
            t.id = all.size() + 1;
            t.x = t.aside = (float) x;
            t.y = (float) y;
            t.lane = lane;
            t.way = way;
            t.confirmed = true;
            t.exact = Math.abs(y) < 12;
            t.state = AroundThing.State.SEEN;
            all.add(t);
            return this;
        }

        /** The last one is what the alert is about: it has its mark in the picture of this side. */
        Street alert(Place side, AlertLevel level) {
            AroundThing t = all.get(all.size() - 1);
            Scene s = scenes[side.ordinal()];
            s.count = 1;
            s.ids[0] = t.id;
            s.kinds[0] = t.kind;
            s.levels[0] = level;
            t.mark(side, t.id);
            return this;
        }

        /** @param dark the side that is not watched, or null. @param lit the side of the alert, or null */
        CarState state(CarState.Say say, Place dark, Place lit) {
            List<CarState.Camera> cameras = new ArrayList<>();
            for (Place p : CarState.SIDES) {
                boolean on = p != dark;
                cameras.add(new CarState.Camera("rec:" + p, p, on, on ? Watch.YES : Watch.NOT, on ? scenes[p.ordinal()] : null, false,
                        p == lit ? say.level : NONE, false, true));
            }
            return new CarState(cameras, say, null, this, 0);
        }
    }

    private static CarState.Say say(PictureWords words, AlertLevel level, Kind kind, String place) {
        String at = words.get("alert_at", words.kind(kind), words.get("place_" + place));
        return new CarState.Say(level, words.get("alert_" + level.name().toLowerCase(Locale.ROOT), at), at, "", "");
    }

    /** Only names that the present model can give: a three-wheeler or a van is a Vehicle. One drives on the left here. */
    private static Map<String, CarState> examples(PictureWords words) {
        Map<String, CarState> all = new LinkedHashMap<>();
        all.put("road", street(false));
        all.put("waiting", street(true));
        all.put("warning", new Street(true)
                .add(Kind.VEHICLE, -3, -.6, Lane.LEFT, Way.STANDING)
                .add(Kind.CAR, .1, -6.5, Lane.OWN, Way.SAME)
                .add(Kind.PERSON, .3, 4.2, Lane.OWN, Way.CROSSING).alert(Place.FRONT, AlertLevel.WARNING)
                .state(say(words, AlertLevel.WARNING, Kind.PERSON, "front"), Place.RIGHT, Place.FRONT));
        all.put("reversing", new Street(false)
                .add(Kind.CAR, -3, -.8, Lane.LEFT, Way.STANDING)
                .add(Kind.VEHICLE, 3.1, .8, Lane.RIGHT, Way.STANDING)
                .add(Kind.CAR, 3.1, -6.5, Lane.RIGHT, Way.STANDING)
                .add(Kind.PERSON, .4, -4, Lane.OWN, Way.STANDING).alert(Place.REAR, AlertLevel.DANGER)
                .state(say(words, AlertLevel.DANGER, Kind.PERSON, "rear"), null, Place.REAR));
        return all;
    }

    /** The same things while the own car drives, and while it waits in traffic. */
    private static CarState street(boolean stands) {
        return new Street(stands)
                .add(Kind.CAR, .1, 7.5, Lane.OWN, Way.SAME)
                .add(Kind.VEHICLE, 3.4, 6, Lane.RIGHT, Way.ONCOMING)
                .add(Kind.BUS, 3.5, -2.6, Lane.RIGHT, Way.ONCOMING)
                .add(Kind.MOTORCYCLE, -1.8, 4.6, Lane.UNCLEAR, Way.SAME)
                .add(Kind.PERSON, -5, 7.5, Lane.ROADSIDE, Way.STANDING)
                .add(Kind.MOTORCYCLE, -2.7, -.8, Lane.LEFT, Way.SAME)
                .add(Kind.VEHICLE, 0, -7, Lane.OWN, Way.SAME)
                .state(CarState.Say.NOTHING, null, null);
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
                Stage stage = new Stage(w, h, LEAST_TEXT, true, true);
                Things things = new Placed();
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
