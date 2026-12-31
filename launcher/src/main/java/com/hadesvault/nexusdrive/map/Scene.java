/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One drawn tile as pixel coordinates, collected from the file and sorted for drawing. Points outside the tile
 * and points that nobody can see are left out. Reused for all tiles; one thread only.
 */
final class Scene implements MapFile.Sink {
    static final int MAX_VALUES = 1_200_000;
    static final int MAX_SHAPES = 40_000;
    /** An area must be so wide, as a share of a tile, to get its name. */
    private static final float LEAST_AREA = 0.25f;
    static final int MAX_LABELS = 48;
    private static final int KEEP_VALUES = 200_000;
    private static final Kind[] KINDS = Kind.values();

    private final Kind[] poiKinds;
    private final Kind[] wayKinds;
    private final String language;
    private final Clip clip = new Clip();

    private int zoom;
    private double tiles;
    private int tileX;
    private int tileY;
    private int size;
    private float margin;
    private Kind wayKind;
    private Kind poiKind;

    /** Pixel x and y in turns. */
    float[] points = new float[8192];
    private int pointCount;
    /** Part p goes from partEnds[p - 1] to partEnds[p] in points. */
    int[] partEnds = new int[1024];
    private int partCount;
    /** Shape s has the parts from shapeEnds[s - 1] to shapeEnds[s]. */
    int[] shapeEnds = new int[512];
    /** Drawing order in the high half, shape number in the low half. */
    long[] order = new long[512];
    private int shapeCount;
    private float[] ring = new float[512];
    final List<Label> labels = new ArrayList<>();
    private boolean sea;
    private boolean full;

    Scene(MapHeader header, String language) {
        poiKinds = Kind.forTags(header.poiTags, true);
        wayKinds = Kind.forTags(header.wayTags, false);
        this.language = language;
    }

    void begin(int zoom, int x, int y, int tilePixels) {
        this.zoom = zoom;
        this.tiles = 1 << zoom;
        tileX = x;
        tileY = y;
        size = tilePixels;
        margin = 12f * tilePixels / 256 + Kind.MOTORWAY.width(zoom, tilePixels);
        pointCount = 0;
        partCount = 0;
        shapeCount = 0;
        labels.clear();
        sea = false;
        full = false;
    }

    /** Call after reading, before drawing. */
    void end() {
        Arrays.sort(order, 0, shapeCount);
    }

    int shapes() {
        return shapeCount;
    }

    /** True when the limits were reached and something was left out. */
    boolean isFull() {
        return full;
    }

    /** The whole tile is sea and nothing else. */
    boolean onlySea() {
        return sea && shapeCount == 1 && labels.isEmpty();
    }

    static Kind kind(long order) {
        return KINDS[(int) (order >>> 32) & 0xFF];
    }

    static int layer(long order) {
        return (int) (order >>> 40);
    }

    void trim() {
        clip.trim();
        if (points.length > KEEP_VALUES) points = new float[8192];
        if (ring.length > KEEP_VALUES) ring = new float[512];
        labels.clear();
    }

    @Override
    public void tile(int baseZoom, int x, int y, boolean water) {
        if (!water) return;
        // The tile, or the part of it that this stored tile covers, is sea.
        double scale = Math.pow(2, zoom - baseZoom);
        float left = cut((x * scale - tileX) * size);
        float top = cut((y * scale - tileY) * size);
        float right = cut(((x + 1) * scale - tileX) * size);
        float bottom = cut(((y + 1) * scale - tileY) * size);
        if (right <= left || bottom <= top || !room(8)) return;
        sea |= left <= 0 && top <= 0 && right >= size && bottom >= size;
        point(left, top);
        point(right, top);
        point(right, bottom);
        point(left, bottom);
        endPart();
        endShape(Kind.SEA, 0);
    }

    private float cut(double v) {
        return (float) Math.max(-margin, Math.min(size + margin, v));
    }

    @Override
    public int wantsWay(int[] tags, int count) {
        wayKind = Kind.of(wayKinds, tags, count);
        if (wayKind == null || wayKind.minZoom > zoom || full) return MapFile.SKIP;
        return (wayKind.type == Kind.Type.ROAD || named(wayKind)) && zoom >= nameZoom(wayKind)
                ? MapFile.SHAPE_AND_NAMES : MapFile.SHAPE;
    }

    @Override
    public boolean wantsPoi(int[] tags, int count) {
        poiKind = Kind.of(poiKinds, tags, count);
        return poiKind != null && poiKind.minZoom <= zoom && labels.size() < MAX_LABELS;
    }

    @Override
    public void poi(int[] tags, int count, String name, int latitude, int longitude) {
        double x = Mercator.x(longitude / 1e6);
        double y = Mercator.y(latitude / 1e6);
        // Only the tile that holds the point shows it, so that a name never comes twice.
        if (Math.floor(x * tiles) != tileX || Math.floor(y * tiles) != tileY) return;
        label(Label.pick(name, language), poiKind, x, y, 0);
    }

    @Override
    public void way(int layer, int[] tags, int count, String name, String ref, int[] coords, int[] ringEnds,
                    int rings) {
        if (full) return;
        boolean area = wayKind.type == Kind.Type.AREA;
        int before = partCount;
        int start = 0;
        for (int r = 0; r < rings; r++) {
            int end = ringEnds[r];
            if (!project(coords, start, end)) return;
            int values = (end - start) * 2;
            if (!room(values * 4)) break;
            if (area && r == 0 && name != null) areaName(name, values);
            if (area) area(values);
            else line(values);
            start = end;
        }
        if (partCount == before) return;
        int firstPart = before;
        endShape(wayKind, layer);
        if (!area && (name != null || ref != null)) roadName(firstPart, name, ref);
    }

    private boolean project(int[] coords, int start, int end) {
        int values = (end - start) * 2;
        if (ring.length < values) ring = new float[Math.max(values, ring.length * 2)];
        for (int i = 0; i < values; i += 2) {
            ring[i] = (float) ((Mercator.x(coords[start * 2 + i + 1] / 1e6) * tiles - tileX) * size);
            ring[i + 1] = (float) ((Mercator.y(coords[start * 2 + i] / 1e6) * tiles - tileY) * size);
        }
        return values > 0;
    }

    private void area(int values) {
        if (values < 6) return;
        int n = clip.area(ring, 0, values, -margin, size + margin);
        if (n < 6) return;
        float[] p = clip.points();
        int before = pointCount;
        for (int i = 0; i < n; i += 2) near(p[i], p[i + 1], before, i == n - 2);
        if (pointCount - before >= 6) endPart();
        else pointCount = before;
    }

    /** Keeps the pieces of a line that can touch the tile. */
    private void line(int values) {
        float low = -margin;
        float high = size + margin;
        int before = pointCount;
        for (int i = 2; i < values; i += 2) {
            float ax = ring[i - 2];
            float ay = ring[i - 1];
            float bx = ring[i];
            float by = ring[i + 1];
            boolean away = Math.max(ax, bx) < low || Math.min(ax, bx) > high
                    || Math.max(ay, by) < low || Math.min(ay, by) > high;
            if (away) {
                before = finishLine(before);
                continue;
            }
            if (pointCount == before) point(ax, ay);
            // The end of a piece is always kept: it is the last point of the line, or the next one is away.
            boolean last = i == values - 2 || leaves(i, low, high);
            near(bx, by, before, last);
        }
        finishLine(before);
    }

    private boolean leaves(int i, float low, float high) {
        float ax = ring[i];
        float ay = ring[i + 1];
        float bx = ring[i + 2];
        float by = ring[i + 3];
        return Math.max(ax, bx) < low || Math.min(ax, bx) > high
                || Math.max(ay, by) < low || Math.min(ay, by) > high;
    }

    private int finishLine(int before) {
        if (pointCount - before >= 4) endPart();
        else pointCount = before;
        return pointCount;
    }

    /** Adds a point unless it is less than half a pixel from the one before. */
    private void near(float x, float y, int first, boolean always) {
        if (!always && pointCount > first && Math.abs(x - points[pointCount - 2]) < 0.5f
                && Math.abs(y - points[pointCount - 1]) < 0.5f) {
            return;
        }
        point(x, y);
    }

    private void point(float x, float y) {
        if (points.length < pointCount + 2) points = Arrays.copyOf(points, points.length * 2);
        points[pointCount++] = x;
        points[pointCount++] = y;
    }

    private boolean room(int values) {
        if (pointCount + values <= MAX_VALUES && shapeCount < MAX_SHAPES) return true;
        full = true;
        return false;
    }

    private void endPart() {
        if (partEnds.length == partCount) partEnds = Arrays.copyOf(partEnds, partCount * 2);
        partEnds[partCount++] = pointCount;
    }

    private void endShape(Kind kind, int layer) {
        if (shapeEnds.length == shapeCount) {
            shapeEnds = Arrays.copyOf(shapeEnds, shapeCount * 2);
            order = Arrays.copyOf(order, shapeCount * 2);
        }
        shapeEnds[shapeCount] = partCount;
        // Areas lie on the ground. Lines keep their layer, so that bridges cross over the road below.
        long level = kind.type == Kind.Type.AREA ? 0 : layer + 6;
        order[shapeCount] = level << 40 | (long) kind.ordinal() << 32 | shapeCount;
        shapeCount++;
    }

    /** Water and parks help to find one's way; the name of a field does not. */
    private static boolean named(Kind kind) {
        return kind == Kind.WATER || kind == Kind.RIVER || kind == Kind.GREEN || kind == Kind.FOREST;
    }

    /** In the middle of a large area. Only the tile that holds this point shows it. Call it before the area is clipped. */
    private void areaName(String name, int values) {
        float left = ring[0];
        float right = ring[0];
        float top = ring[1];
        float bottom = ring[1];
        for (int i = 2; i < values; i += 2) {
            left = Math.min(left, ring[i]);
            right = Math.max(right, ring[i]);
            top = Math.min(top, ring[i + 1]);
            bottom = Math.max(bottom, ring[i + 1]);
        }
        float x = (left + right) / 2;
        float y = (top + bottom) / 2;
        if (right - left < LEAST_AREA * size || x < 0 || y < 0 || x >= size || y >= size) return;
        label(Label.pick(name, language), wayKind, (tileX + x / size) / tiles, (tileY + y / size) / tiles, 0);
    }

    private static int nameZoom(Kind kind) {
        switch (kind) {
            case WATER:
            case RIVER:
                return 12;
            case GREEN:
            case FOREST:
                return 14;
            case MOTORWAY:
            case TRUNK:
            case PRIMARY:
                return 11;
            case SECONDARY:
                return 13;
            case TERTIARY:
                return 14;
            default:
                return 16;
        }
    }

    /** Puts the name on the longest straight piece whose middle is inside this tile. */
    private void roadName(int firstPart, String name, String ref) {
        String text = Label.pick(zoom < 14 && ref != null || name == null ? ref : name, language);
        if (text == null) return;
        float best = 24f * size / 256;
        float bestX = -1;
        float bestY = -1;
        float angle = 0;
        int from = firstPart == 0 ? 0 : partEnds[firstPart - 1];
        for (int part = firstPart; part < partCount; part++) {
            int to = partEnds[part];
            for (int i = from + 2; i < to; i += 2) {
                float x = (points[i] + points[i - 2]) / 2;
                float y = (points[i + 1] + points[i - 1]) / 2;
                float length = Math.abs(points[i] - points[i - 2]) + Math.abs(points[i + 1] - points[i - 1]);
                if (length > best && x >= 0 && y >= 0 && x < size && y < size) {
                    best = length;
                    bestX = x;
                    bestY = y;
                    angle = (float) Math.toDegrees(Math.atan2(points[i + 1] - points[i - 1], points[i] - points[i - 2]));
                }
            }
            from = to;
        }
        if (bestX >= 0) {
            label(text, wayKind, (tileX + bestX / size) / tiles, (tileY + bestY / size) / tiles, angle);
        }
    }

    private void label(String text, Kind kind, double x, double y, float angle) {
        if (text == null || labels.size() >= MAX_LABELS) return;
        for (int i = 0; i < labels.size(); i++) {
            if (labels.get(i).text.equals(text)) return;
        }
        labels.add(new Label(text, kind, x, y, angle));
    }
}
