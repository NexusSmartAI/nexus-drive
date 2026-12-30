/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.radar.ui;

import com.hadesvault.radar.Marks;
import com.hadesvault.radar.PictureWords;
import com.hadesvault.radar.core.Scene;
import com.hadesvault.radar.core.detect.Kind;
import com.hadesvault.radar.core.feature.AlertLevel;
import com.hadesvault.radar.core.recorder.RecorderShot;
import com.hadesvault.radar.core.source.Place;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Locale;

import javax.imageio.ImageIO;

/**
 * For the pictures of the README: four drawn camera pictures, and the boxes and names that the real classes of the live page
 * put on them. The road and everything on it are made up.
 */
public final class LiveParts {
    private static final int W = 960;
    private static final int H = 540;
    /** Height of the horizon, as a share of the picture. */
    private static final float FAR = .44f;
    private static final float MEET = .49f;
    private static final float LINE_LEFT = .12f;
    private static final float LINE_RIGHT = .90f;
    private static final AlertLevel NONE = AlertLevel.NONE;

    /** Kind, level, left, top, right, bottom. */
    private static final Object[][] FRONT = {
            {Kind.VEHICLE, AlertLevel.WARNING, .30f, .42f, .455f, .74f},
            {Kind.VEHICLE, NONE, .685f, .26f, .85f, .64f},
            {Kind.OBJECT, NONE, .525f, .72f, .60f, .84f},
            {Kind.ROAD_SIGN, NONE, .895f, .27f, .935f, .35f},
            {Kind.MOTORCYCLE, NONE, .205f, .42f, .265f, .65f},
            {Kind.PERSON, NONE, .935f, .44f, .975f, .70f},
            {Kind.ANIMAL, NONE, .06f, .58f, .16f, .71f},
            {Kind.CAR, NONE, .555f, .41f, .635f, .525f}};
    private static final Object[][] REAR = {{Kind.CAR, NONE, .30f, .40f, .52f, .72f}};
    private static final Object[][] LEFT = {{Kind.VEHICLE, NONE, .50f, .18f, .88f, .70f}};
    private static final Object[][] RIGHT = {{Kind.PERSON, NONE, .2f, .3f, .31f, .85f}};

    private final Graphics2D g;

    private LiveParts(Graphics2D g) {
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    // ---- Drawing the made-up road

    private void color(int rgb) {
        g.setColor(new Color(rgb));
    }

    private void box(float x, float y, float w, float h) {
        g.fill(new Rectangle2D.Float(x, y, w, h));
    }

    private void round(float x, float y, float w, float h, float r) {
        g.fill(new RoundRectangle2D.Float(x, y, w, h, r, r));
    }

    private void oval(float x, float y, float w, float h) {
        g.fill(new Ellipse2D.Float(x, y, w, h));
    }

    private void area(float... xy) {
        Path2D p = new Path2D.Float();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.closePath();
        g.fill(p);
    }

    private void shadow(float x, float y, float w, float h) {
        g.setColor(new Color(0, 0, 0, 90));
        oval(x, y, w, h);
    }

    private void road(float meet, int sky, boolean front) {
        g.setPaint(new GradientPaint(0, 0, new Color(sky), 0, H * .45f, new Color(0xDEE8EE)));
        g.fillRect(0, 0, W, H);
        color(0x6C8C5C);
        box(0, H * .42f, W, H);
        for (int i = 0; i < 14; i++) {
            g.setColor(new Color(64 + i * 3, 104 + i * 4 % 30, 62));
            oval(i * W / 13f - 60, H * .27f + (i * 37 % 30), 130, 110);
        }
        color(0x62666A);
        area(meet - 30, H * FAR, meet + 30, H * FAR, W * 1.15f, H, -W * .15f, H);
        color(0xECECE2);
        if (front) {
            dashes(LINE_LEFT, 1);
            dashes(LINE_RIGHT, .5f);
        } else {
            for (int i = 0; i < 7; i++) {
                float a = (float) Math.pow(i / 7f, 2);
                float b = (float) Math.pow((i + .5f) / 7f, 2);
                float x1 = meet + (W * .5f - meet) * a;
                float x2 = meet + (W * .5f - meet) * b;
                float y1 = H * (FAR + (1 - FAR) * a);
                float y2 = H * (FAR + (1 - FAR) * b);
                area(x1 - 1 - 7 * a, y1, x1 + 1 + 7 * a, y1, x2 + 1 + 7 * b, y2, x2 - 1 - 7 * b, y2);
            }
        }
    }

    /** Where a line of the own lane is at this height, as a share of the width. @param near where it leaves the picture below */
    private static float line(float near, float y) {
        return MEET + (near - MEET) * (y - FAR) / (1 - FAR);
    }

    private void dashes(float near, float length) {
        for (int i = 0; i < 9; i++) {
            float a = (float) Math.pow(i / 9f, 2);
            float b = (float) Math.pow((i + length) / 9f, 2);
            float y1 = FAR + (1 - FAR) * a;
            float y2 = FAR + (1 - FAR) * b;
            float x1 = line(near, y1) * W;
            float x2 = line(near, y2) * W;
            area(x1 - 1 - 8 * a, y1 * H, x1 + 1 + 8 * a, y1 * H, x2 + 1 + 8 * b, y2 * H, x2 - 1 - 8 * b, y2 * H);
        }
    }

    private void things(Object[][] all) {
        for (int i = all.length - 1; i >= 0; i--) {
            float l = (float) all[i][2] * W;
            float t = (float) all[i][3] * H;
            float w = (float) all[i][4] * W - l;
            float h = (float) all[i][5] * H - t;
            switch ((Kind) all[i][0]) {
                case PERSON: person(l, t, w, h, 0xD29628); break;
                case MOTORCYCLE: rider(l, t, w, h); break;
                case ANIMAL: goat(l, t, w, h); break;
                case ROAD_SIGN: sign(l, t, w, h); break;
                case OBJECT: carton(l, t, w, h); break;
                case CAR: car(l, t, w, h, all.length == 1 ? 0xB0BAC4 : 0x3C5682); break;
                default:
                    if (i == 0 && all == FRONT) threeWheeler(l, t, w, h);
                    else lorry(l, t, w, h);
            }
        }
    }

    private void wheels(float l, float t, float w, float h, float inset, float wide) {
        color(0x141416);
        round(l + w * inset, t + h * .78f, w * wide, h * .22f, 6);
        round(l + w * (1 - inset - wide), t + h * .78f, w * wide, h * .22f, 6);
    }

    private void lamps(float l, float t, float w, float h, float at) {
        color(0xD63028);
        box(l + w * .04f, t + h * at, w * .12f, h * .11f);
        box(l + w * .84f, t + h * at, w * .12f, h * .11f);
    }

    private void car(float l, float t, float w, float h, int color) {
        shadow(l - w * .05f, t + h * .9f, w * 1.1f, h * .18f);
        wheels(l, t, w, h, .07f, .2f);
        color(color);
        round(l, t + h * .38f, w, h * .47f, w * .15f);
        round(l + w * .12f, t, w * .76f, h * .6f, w * .2f);
        color(0x283742);
        round(l + w * .19f, t + h * .08f, w * .62f, h * .3f, w * .1f);
        lamps(l, t, w, h, .52f);
    }

    private void lorry(float l, float t, float w, float h) {
        shadow(l - w * .05f, t + h * .9f, w * 1.1f, h * .18f);
        wheels(l, t, w, h, .07f, .2f);
        color(0xD4CEBE);
        round(l, t, w, h * .85f, 8);
        color(0x948F85);
        for (int i = 1; i < 5; i++) box(l + w * i / 5, t + h * .05f, 2, h * .65f);
        lamps(l, t, w, h, .52f);
    }

    private void threeWheeler(float l, float t, float w, float h) {
        shadow(l, t + h * .92f, w, h * .12f);
        wheels(l, t, w, h, .06f, .14f);
        color(0x222226);
        round(l + w * .04f, t, w * .92f, h * .55f, w * .35f);
        color(0x96AAB4);
        round(l + w * .24f, t + h * .14f, w * .52f, h * .18f, 8);
        color(0x288250);
        round(l, t + h * .46f, w, h * .42f, w * .15f);
        lamps(l, t, w, h, .56f);
    }

    private void person(float l, float t, float w, float h, int coat) {
        color(0x3C2C24);
        oval(l + w * .3f, t, w * .4f, h * .17f);
        color(coat);
        round(l + w * .12f, t + h * .17f, w * .76f, h * .42f, w * .4f);
        color(0x283046);
        box(l + w * .22f, t + h * .55f, w * .22f, h * .45f);
        box(l + w * .56f, t + h * .55f, w * .22f, h * .45f);
    }

    private void rider(float l, float t, float w, float h) {
        person(l + w * .12f, t, w * .76f, h * .74f, 0x46785A);
        color(0x18181A);
        round(l + w * .36f, t + h * .6f, w * .28f, h * .4f, 8);
        color(0xBE3C28);
        round(l + w * .2f, t + h * .46f, w * .6f, h * .2f, 10);
        color(0xD63028);
        box(l + w * .42f, t + h * .54f, w * .16f, h * .05f);
    }

    private void goat(float l, float t, float w, float h) {
        color(0xC4B49C);
        for (float x : new float[]{.2f, .32f, .62f, .72f}) box(l + w * x, t + h * .58f, w * .06f, h * .42f);
        round(l + w * .12f, t + h * .28f, w * .68f, h * .38f, w * .25f);
        oval(l + w * .7f, t + h * .04f, w * .3f, h * .28f);
        box(l + w * .7f, t + h * .18f, w * .13f, h * .25f);
        color(0x504232);
        g.setStroke(new BasicStroke(3));
        g.draw(new Line2D.Float(l + w * .8f, t + h * .08f, l + w * .7f, t));
    }

    private void sign(float l, float t, float w, float h) {
        color(0x787C80);
        box(l + w * .45f, t + h, w * .1f, H * .62f - t - h);
        color(0x1E1E1E);
        area(l + w / 2, t - 3, l + w + 3, t + h / 2, l + w / 2, t + h + 3, l - 3, t + h / 2);
        color(0xF0C428);
        area(l + w / 2, t, l + w, t + h / 2, l + w / 2, t + h, l, t + h / 2);
    }

    private void carton(float l, float t, float w, float h) {
        shadow(l, t + h - 8, w + 6, 16);
        color(0xB08858);
        box(l, t, w, h);
        color(0xCEAA78);
        box(l, t, w, h * .2f);
    }

    // ---- What the live page puts on them

    private static String f(String format, Object... values) {
        return String.format(Locale.ROOT, format, values);
    }

    /** Boxes, colours and names for one picture on the page, as JSON. The last ones are drawn last. */
    private static String marks(Object[][] all, PictureWords words, int w, int h, float[] free) {
        // The present model finds hardly any road sign, so the example marks none.
        all = Arrays.stream(all).filter(x -> x[0] != Kind.ROAD_SIGN).toArray(Object[][]::new);
        Scene s = new Scene();
        s.count = all.length;
        s.placedMs = 900;
        for (int i = 0; i < all.length; i++) {
            s.kinds[i] = (Kind) all[i][0];
            s.levels[i] = (AlertLevel) all[i][1];
            s.ids[i] = i;
            s.seenMs[i] = 900;
            for (int k = 0; k < 4; k++) s.boxes[i * 4 + k] = (float) all[i][2 + k];
        }
        BoxPlaces places = new BoxPlaces();
        places.take(s);
        s = places.scene();
        if (s.count != all.length || places.strength(1000) != 1) throw new IllegalStateException("too old to be drawn");
        Font font = new Font("Arial", Font.BOLD, 22);
        FontRenderContext exact = new FontRenderContext(null, true, true);
        float[] boxes = new float[s.boxes.length];
        float[] widths = new float[s.kinds.length];
        for (int i = 0; i < s.count; i++) {
            for (int k = 0; k < 4; k++) boxes[i * 4 + k] = s.boxes[i * 4 + k] * (k % 2 == 0 ? w : h);
            widths[i] = (float) font.getStringBounds(words.kind(s.kinds[i]), exact).getWidth() + 14;
        }
        NamePlan plan = new NamePlan();
        boolean large = free != null;
        if (large) {
            plan.keepFree(free[0], free[1], free[2]);
            plan.place(s.count, boxes, widths, 28, w, h);
        }
        StringBuilder o = new StringBuilder("[");
        for (int i = s.count - 1; i >= 0; i--) {
            AlertLevel level = BoxPainter.look(s.levels[i], s.kinds[i], (boxes[i * 4 + 3] - boxes[i * 4 + 1]) / h);
            float wide = (level == NONE ? 2.5f : level == AlertLevel.NOTICE ? 3.5f : 5.5f) * (large ? 1 : .5f);
            o.append(o.length() > 1 ? "," : "").append(f("{\"box\":[%.1f,%.1f,%.1f,%.1f],\"wide\":%.2f,\"color\":\"#%06X\",\"name\":\"%s\",\"plate\":[%.1f,%.1f,%.1f]}",
                    boxes[i * 4], boxes[i * 4 + 1], boxes[i * 4 + 2], boxes[i * 4 + 3], wide, Marks.color(level) & 0xFFFFFF,
                    large && plan.shown[i] ? words.kind(s.kinds[i]) : "", plan.left[i], plan.top[i], widths[i]));
        }
        return o.append("]").toString();
    }

    private static String lane(int w, int h) {
        StringBuilder o = new StringBuilder("[");
        for (float near : new float[]{LINE_LEFT, LINE_RIGHT}) {
            o.append(near == LINE_LEFT ? "[" : ",[");
            for (int i = 0; i < 10; i++) {
                float y = .97f - i * (near == LINE_LEFT ? .024f : .037f);
                o.append(i > 0 ? "," : "").append(f("[%.1f,%.1f]", line(near, y) * w, y * h));
            }
            o.append("]");
        }
        return o.append("]").toString();
    }

    private static void save(RecorderShot shot, Place place, int w, int h, File to) throws Exception {
        long size = ReadPlan.size(W, H, w, h);
        ImageIO.write(shot.view(place, (int) (size >> 32), (int) size), "png", to);
    }

    /** The folder res/values, the folder for the parts, size of the large picture, of a small one, and the free corner of the large one. */
    public static void main(String[] a) throws Exception {
        PictureWords words = new PictureWords(new File(a[0]));
        int[] n = Arrays.stream(a).skip(2).mapToInt(Integer::parseInt).toArray();
        Place[] order = {Place.FRONT, Place.REAR, Place.LEFT, Place.RIGHT};
        Object[][][] seen = {FRONT, REAR, LEFT, RIGHT};
        int[] meet = {470, 430, 700, 250};
        int[] sky = {0x78A8D6, 0x8CB2D6, 0x96B4CD, 0x84ACD2};
        BufferedImage all = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_RGB);
        StringBuilder small = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            Graphics2D g = all.createGraphics();
            g.translate(i % 2 * W, i / 2 * H);
            g.clipRect(0, 0, W, H);
            LiveParts p = new LiveParts(g);
            p.road(meet[i], sky[i], i == 0);
            p.things(seen[i]);
            g.dispose();
            small.append(i > 0 ? "," : "").append(marks(seen[i], words, n[2], n[3], null));
        }
        RecorderShot shot = new RecorderShot(all);
        save(shot, Place.FRONT, n[0], n[1], new File(a[1], "large.png"));
        for (int i = 0; i < 4; i++) {
            save(shot, order[i], n[2], n[3], new File(a[1], "small" + i + ".png"));
            // For the set-up of a recorder, where each view fills a quarter of the whole picture.
            save(shot, order[i], n[0] / 2, n[1] / 2, new File(a[1], "quarter" + i + ".png"));
        }
        String json = "{\"large\":" + marks(FRONT, words, n[0], n[1], new float[]{n[4], n[5], 8}) + ",\"lane\":" + lane(n[0], n[1]) + ",\"small\":[" + small + "]}";
        Files.write(new File(a[1], "live.json").toPath(), json.getBytes(StandardCharsets.UTF_8));
    }
}
