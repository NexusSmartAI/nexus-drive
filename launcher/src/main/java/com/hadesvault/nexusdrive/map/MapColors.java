/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.EnumMap;
import java.util.Map;

/** Day and night colours of the map. */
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

    static final MapColors DAY = new MapColors(false);
    static final MapColors NIGHT = new MapColors(true);

    final boolean night;
    final int land;
    final int sea;
    /** Where the map file has no data. */
    final int outside;
    final int label;
    /** A thin edge around names, in a colour close to the ground. */
    final int halo;
    private final Map<Kind, Integer> fill = new EnumMap<>(Kind.class);
    private final Map<Kind, Integer> edge = new EnumMap<>(Kind.class);

    private MapColors(boolean night) {
        this.night = night;
        land = night ? 0xFF1A2024 : 0xFFF1EFE9;
        sea = night ? 0xFF10273A : 0xFFAFD0E2;
        outside = night ? 0xFF101416 : 0xFFDDDFDE;
        label = night ? 0xFFE6EAEC : 0xFF1F282D;
        halo = night ? 0xFF12171A : 0xFFFBFAF7;
        set(Kind.SEA, sea, sea);
        set(Kind.LAND, land, land);
        set(Kind.TOWN_AREA, 0xFFE7E4DC, 0xFF20272C);
        set(Kind.INDUSTRY, 0xFFE2DEE2, 0xFF23262D);
        set(Kind.FARM, 0xFFECEBD6, 0xFF1D2422);
        set(Kind.FOREST, 0xFFC7DDBB, 0xFF182B20);
        set(Kind.GREEN, 0xFFD6E7C8, 0xFF1A2F24);
        set(Kind.SAND, 0xFFF2E6BE, 0xFF2C2A20);
        set(Kind.AIRFIELD, 0xFFE0E1EA, 0xFF22262F);
        set(Kind.WATER, 0xFFAFD0E2, 0xFF10273A);
        set(Kind.BUILDING, 0xFFD8D1C6, 0xFF2A3238);
        set(Kind.STREAM, 0xFF93BFD8, 0xFF1C3E58);
        set(Kind.RIVER, 0xFF93BFD8, 0xFF1C3E58);
        set(Kind.BORDER, 0xFF9A7FA6, 0xFF6B5A78);
        set(Kind.RUNWAY, 0xFFBFC2CE, 0xFF3A404C);
        set(Kind.RAIL, 0xFF84888C, 0xFF5B646A);
        road(Kind.PATH, 0xFFB9A58C, 0xFFB9A58C, 0xFF46433D, 0xFF46433D);
        road(Kind.TRACK, 0xFFC4AE8C, 0xFFC4AE8C, 0xFF4B473D, 0xFF4B473D);
        road(Kind.SERVICE, 0xFFFFFFFF, 0xFFCFCBC2, 0xFF39434A, 0xFF14191C);
        road(Kind.MINOR, 0xFFFFFFFF, 0xFFC4BFB4, 0xFF46525A, 0xFF12171A);
        road(Kind.TERTIARY, 0xFFFFFCE0, 0xFFB9AF8C, 0xFF56636B, 0xFF12171A);
        road(Kind.SECONDARY, 0xFFFFE9A3, 0xFFB99B4A, 0xFF6B7066, 0xFF14181A);
        road(Kind.PRIMARY, 0xFFFFD27A, 0xFFB5822F, 0xFF87795A, 0xFF17181A);
        road(Kind.TRUNK, 0xFFFFB770, 0xFFB0682B, 0xFF9C7C4E, 0xFF1A1816);
        road(Kind.MOTORWAY, 0xFFF79A6B, 0xFFA84E28, 0xFFB37A4C, 0xFF1C1715);
        set(Kind.FUEL, 0xFF1B6B3A, 0xFF6FCF97);
        set(Kind.HOSPITAL, 0xFFB3261E, 0xFFFF8A80);
    }

    static MapColors of(boolean night) {
        return night ? NIGHT : DAY;
    }

    int fill(Kind kind) {
        Integer c = fill.get(kind);
        return c == null ? label : c;
    }

    int edge(Kind kind) {
        Integer c = edge.get(kind);
        return c == null ? fill(kind) : c;
    }

    private void set(Kind kind, int day, int dark) {
        fill.put(kind, night ? dark : day);
    }

    private void road(Kind kind, int day, int dayEdge, int dark, int darkEdge) {
        fill.put(kind, night ? dark : day);
        edge.put(kind, night ? darkEdge : dayEdge);
    }
}
