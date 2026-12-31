/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Theme;

import java.util.EnumMap;
import java.util.Map;

/** The colours of the map in each theme. */
final class MapColors {
    /**
     * Turns the bright online map into a dark one: light becomes dark and dark becomes light, the colours stay near
     * their own hue. In the form of android.graphics.ColorMatrix: red, green, blue, alpha, fixed part.
     */
    static float[] darkPicture() {
        float strength = 0.8f;
        float base = strength * 255 + 16;
        float r = -2 * 0.213f * strength;
        float g = -2 * 0.715f * strength;
        float b = -2 * 0.072f * strength;
        return new float[]{
                strength + r, g, b, 0, base,
                r, strength + g, b, 0, base,
                r, g, strength + b, 0, base,
                0, 0, 0, 1, 0};
    }

    private static final MapColors[] ALL = new MapColors[Theme.values().length];

    final Theme theme;
    final int land;
    final int sea;
    /** Where the map file has no data. */
    final int outside;
    final int label;
    /** A thin edge around names, in a colour close to the ground. */
    final int halo;
    /** Names of lakes and rivers, and of parks. */
    final int waterLabel;
    final int parkLabel;
    private final Map<Kind, Integer> fill = new EnumMap<>(Kind.class);
    private final Map<Kind, Integer> edge = new EnumMap<>(Kind.class);

    /**
     * Everything is a step between a few colours of the palette, so that the map belongs to its theme. A more important road
     * is lighter and wider. No road is yellow or red as on paper: these are the colours of warnings.
     */
    private MapColors(Palette p) {
        theme = p.theme;
        land = p.mapLand;
        sea = p.mapWater;
        outside = Palette.mix(land, 0xFF000000, 0.25f);
        label = p.mapLabel;
        halo = Palette.mix(land, 0xFF000000, 0.2f);
        waterLabel = p.mapWaterLabel;
        parkLabel = p.mapParkLabel;
        set(Kind.SEA, sea);
        set(Kind.LAND, land);
        set(Kind.TOWN_AREA, Palette.mix(land, p.mapBlock, 0.5f));
        set(Kind.INDUSTRY, p.mapBlock);
        set(Kind.FARM, Palette.mix(land, p.mapPark, 0.2f));
        set(Kind.FOREST, Palette.mix(land, p.mapPark, 0.8f));
        set(Kind.GREEN, p.mapPark);
        set(Kind.SAND, Palette.mix(land, 0xFF6B6248, 0.25f));
        set(Kind.AIRFIELD, p.mapBlock);
        set(Kind.WATER, sea);
        set(Kind.BUILDING, Palette.mix(p.mapBlock, p.mapMinor, 0.5f));
        set(Kind.STREAM, Palette.mix(sea, waterLabel, 0.12f));
        set(Kind.RIVER, Palette.mix(sea, waterLabel, 0.12f));
        set(Kind.BORDER, Palette.mix(land, label, 0.35f));
        set(Kind.RUNWAY, p.mapMinor);
        set(Kind.RAIL, Palette.mix(land, label, 0.3f));
        road(Kind.PATH, p.mapMinor);
        road(Kind.TRACK, p.mapMinor);
        road(Kind.SERVICE, p.mapMinor);
        road(Kind.MINOR, Palette.mix(p.mapMinor, p.mapRoad, 0.3f));
        road(Kind.TERTIARY, Palette.mix(p.mapMinor, p.mapRoad, 0.7f));
        road(Kind.SECONDARY, p.mapRoad);
        road(Kind.PRIMARY, Palette.mix(p.mapRoad, label, 0.12f));
        road(Kind.TRUNK, Palette.mix(p.mapRoad, label, 0.22f));
        road(Kind.MOTORWAY, Palette.mix(p.mapRoad, label, 0.34f));
        set(Kind.FUEL, waterLabel);
        set(Kind.HOSPITAL, label);
    }

    static synchronized MapColors of(Theme theme) {
        int i = theme.ordinal();
        if (ALL[i] == null) ALL[i] = new MapColors(Palette.of(theme));
        return ALL[i];
    }

    int fill(Kind kind) {
        Integer c = fill.get(kind);
        return c == null ? label : c;
    }

    int edge(Kind kind) {
        Integer c = edge.get(kind);
        return c == null ? fill(kind) : c;
    }

    /** For the name of a thing of this kind. */
    int label(Kind kind) {
        switch (kind) {
            case WATER:
            case RIVER:
                return waterLabel;
            case GREEN:
            case FOREST:
                return parkLabel;
            default:
                return label;
        }
    }

    private void set(Kind kind, int color) {
        fill.put(kind, color);
    }

    private void road(Kind kind, int color) {
        fill.put(kind, color);
        edge.put(kind, halo);
    }
}
