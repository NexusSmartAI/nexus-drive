/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Theme;

/** For the pictures of the README: the real colours of the map, as JSON. */
public final class MapNumbers {
    private static final Kind[] USED = {Kind.LAND, Kind.TOWN_AREA, Kind.WATER, Kind.GREEN, Kind.FOREST, Kind.BUILDING, Kind.MINOR, Kind.SECONDARY, Kind.PRIMARY};

    private MapNumbers() {
    }

    private static String color(String name, int argb) {
        return "\"" + name + "\":\"" + String.format("#%06X", argb & 0xFFFFFF) + "\"";
    }

    private static String colors(Theme theme) {
        MapColors c = MapColors.of(theme);
        StringBuilder s = new StringBuilder("{").append(color("label", c.label)).append(',').append(color("halo", c.halo));
        for (Kind k : USED) s.append(',').append(color(k.name(), c.fill(k))).append(',').append(color(k.name() + "_EDGE", c.edge(k)));
        return s.append('}').toString();
    }

    public static void main(String[] a) {
        System.out.println("{\"dark\":" + colors(Theme.GRAPHITE) + "}");
    }
}
