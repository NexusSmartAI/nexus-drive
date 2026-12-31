/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import java.util.HashMap;
import java.util.Map;

/**
 * What a map object is for this app. The order is the drawing order: areas first, then lines from small to large.
 * When an object has several tags, the last kind in this list wins.
 */
enum Kind {
    SEA(Type.AREA, 0, 0),
    LAND(Type.AREA, 0, 0),
    TOWN_AREA(Type.AREA, 9, 0),
    INDUSTRY(Type.AREA, 11, 0),
    FARM(Type.AREA, 12, 0),
    FOREST(Type.AREA, 8, 0),
    GREEN(Type.AREA, 11, 0),
    SAND(Type.AREA, 12, 0),
    AIRFIELD(Type.AREA, 11, 0),
    WATER(Type.AREA, 0, 0),
    BUILDING(Type.AREA, 15, 0),

    STREAM(Type.LINE, 13, 1f),
    RIVER(Type.LINE, 8, 2.4f),
    BORDER(Type.LINE, 4, 1.2f),
    RUNWAY(Type.LINE, 12, 6f),

    PATH(Type.ROAD, 15, 0.7f),
    TRACK(Type.ROAD, 14, 0.9f),
    SERVICE(Type.ROAD, 14, 1.2f),
    RAIL(Type.LINE, 9, 1.1f),
    MINOR(Type.ROAD, 12, 1.9f),
    TERTIARY(Type.ROAD, 10, 2.8f),
    SECONDARY(Type.ROAD, 8, 4.0f),
    PRIMARY(Type.ROAD, 7, 4.5f),
    TRUNK(Type.ROAD, 5, 5.0f),
    MOTORWAY(Type.ROAD, 4, 5.6f),

    HOSPITAL(Type.PLACE, 15, 0),
    FUEL(Type.PLACE, 14, 0),
    HAMLET(Type.PLACE, 14, 0),
    SUBURB(Type.PLACE, 12, 0),
    VILLAGE(Type.PLACE, 12, 0),
    TOWN(Type.PLACE, 8, 0),
    CITY(Type.PLACE, 5, 0);

    enum Type { AREA, LINE, ROAD, PLACE }

    final Type type;
    /** Not drawn when the map is further out than this. */
    final int minZoom;
    /** Line width at zoom 14 on a tile of 256 pixels. */
    final float width;

    Kind(Type type, int minZoom, float width) {
        this.type = type;
        this.minZoom = minZoom;
        this.width = width;
    }

    private static final Map<String, Kind> TAGS = new HashMap<>();

    static {
        add(SEA, "natural", "sea");
        add(LAND, "natural", "nosea");
        add(TOWN_AREA, "landuse", "residential", "commercial", "retail");
        add(INDUSTRY, "landuse", "industrial", "railway", "military", "quarry", "construction");
        add(FARM, "landuse", "farm", "farmland", "farmyard", "orchard", "vineyard");
        add(FOREST, "landuse", "forest");
        add(FOREST, "natural", "wood");
        add(GREEN, "landuse", "grass", "meadow", "village_green", "recreation_ground", "cemetery", "allotments");
        add(GREEN, "natural", "scrub", "heath", "grassland", "wetland", "marsh");
        add(GREEN, "leisure", "park", "garden", "golf_course", "pitch", "nature_reserve", "common");
        add(SAND, "natural", "beach", "sand");
        add(AIRFIELD, "aeroway", "aerodrome", "apron");
        add(WATER, "natural", "water");
        add(WATER, "waterway", "riverbank", "dock");
        add(WATER, "landuse", "reservoir", "basin", "salt_pond");
        add(BUILDING, "building", "yes", "house", "residential", "apartments", "commercial", "retail",
                "industrial", "school", "hospital", "hotel", "church", "garage", "public");
        add(STREAM, "waterway", "stream", "ditch", "drain");
        add(RIVER, "waterway", "river", "canal");
        add(BORDER, "admin_level", "2");
        add(RUNWAY, "aeroway", "runway");
        add(PATH, "highway", "path", "footway", "cycleway", "bridleway", "steps");
        add(TRACK, "highway", "track");
        add(SERVICE, "highway", "service", "pedestrian", "byway");
        add(RAIL, "railway", "rail", "light_rail", "narrow_gauge", "monorail");
        add(MINOR, "highway", "residential", "unclassified", "living_street", "road");
        add(TERTIARY, "highway", "tertiary", "tertiary_link");
        add(SECONDARY, "highway", "secondary", "secondary_link");
        add(PRIMARY, "highway", "primary", "primary_link");
        add(TRUNK, "highway", "trunk", "trunk_link");
        add(MOTORWAY, "highway", "motorway", "motorway_link");
        add(HOSPITAL, "amenity", "hospital");
        add(FUEL, "amenity", "fuel");
        add(HAMLET, "place", "hamlet");
        add(SUBURB, "place", "suburb");
        add(VILLAGE, "place", "village");
        add(TOWN, "place", "town");
        add(CITY, "place", "city");
    }

    private static void add(Kind kind, String key, String... values) {
        for (String v : values) TAGS.put(key + "=" + v, kind);
    }

    /** The kind for each tag of a file; null for tags that are not drawn. */
    static Kind[] forTags(String[] tags, boolean places) {
        Kind[] out = new Kind[tags.length];
        for (int i = 0; i < tags.length; i++) {
            Kind k = TAGS.get(tags[i]);
            if (k != null && (k.type == Type.PLACE) == places) out[i] = k;
        }
        return out;
    }

    /** The kind of an object with these tags, or null. */
    static Kind of(Kind[] kinds, int[] tags, int count) {
        Kind best = null;
        for (int i = 0; i < count; i++) {
            Kind k = kinds[tags[i]];
            if (k != null && (best == null || k.ordinal() > best.ordinal())) best = k;
        }
        return best;
    }

    /** Line width in pixels for a zoom level. */
    float width(int zoom, int tilePixels) {
        double grow = Math.pow(zoom > 14 ? 1.55 : 1.22, zoom - 14);
        // Close to the car the streets should stand out as clear bands, more than houses and paths do.
        if (zoom > 14 && type == Type.ROAD && ordinal() >= MINOR.ordinal()) {
            grow = Math.pow(1.9, Math.min(zoom, 16) - 14) * Math.pow(1.45, Math.max(0, zoom - 16));
        }
        return (float) (Math.max(0.6, width * grow) * tilePixels / 256);
    }
}
