/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.view.View;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.PositionSource;

import java.lang.reflect.Field;

import screens.Stage;

/** A made-up town for the pictures: no real place, and no map data of anybody. */
public final class Town {
    private static final int ZOOM = 16;
    private static final double WORLD = 256.0 * (1 << ZOOM);
    private static final String[] TAGS = {"highway=residential", "highway=secondary", "natural=water", "leisure=park",
            "landuse=industrial"};

    private final MapEncoder file = new MapEncoder();
    /** The place of the car, in pixels of the whole world. */
    private final double x;
    private final double y;

    private Town() {
        file.wayTags = TAGS;
        x = (file.left() + file.column + 0.5) * 1024;
        y = (file.top() + file.row + 0.5) * 1024;
        int[] xs = {-360, -262, -176, -92, 0, 92, 176, 262, 360};
        int[] ys = {-330, -236, -150, -62, 28, 112, 196};
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 6; j++) {
                if (i > 4 && i < 7 && j == 1 || i < 3 && j == 0) continue;
                way(4, null, xs[i] + 9, ys[j] + 9, xs[i + 1] - 9, ys[j] + 9, xs[i + 1] - 9, ys[j + 1] - 9, xs[i] + 9, ys[j + 1] - 9,
                        xs[i] + 9, ys[j] + 9);
            }
        }
        way(3, "City Park", 101, -227, 253, -227, 253, -159, 101, -159, 101, -227);
        way(2, "Lake", -380, -340, -114, -340, -116, -290, -154, -250, -200, -235, -232, -196, -290, -178, -380, -166, -380, -340);
        for (int v : new int[]{-262, -176, -92, 92, 176, 262}) way(0, null, v, -340, v, 200);
        for (int v : new int[]{-236, -150, 28, 112}) way(0, null, -380, v, 380, v);
        way(1, null, 0, -340, 0, 240);
        way(1, "Example Street", -380, -62, 0, -62, 380, -62);
    }

    private void way(int tag, String name, int... at) {
        MapEncoder.Way w = new MapEncoder.Way();
        w.zoom = 12;
        w.tags = new int[]{tag};
        w.name = name;
        int[] places = new int[at.length];
        for (int i = 0; i < at.length; i += 2) {
            places[i] = (int) Math.round(Mercator.latitude((y + at[i + 1]) / WORLD) * 1e6);
            places[i + 1] = (int) Math.round(Mercator.longitude((x + at[i]) / WORLD) * 1e6);
        }
        w.blocks = new int[][][]{{places}};
        file.ways.add(w);
    }

    /** Opens it as the map of the app, without a file. Call it before the first screen. */
    public static Town open(Core core) throws Exception {
        Town t = new Town();
        MapStore store = MapStore.get(core);
        MapFile f = new MapFile(MapEncoder.bytes(t.file.build()));
        set(store, "laneFile", f);
        set(store, "laneScene", new Scene(f.header, "en"));
        set(store, "header", f.header);
        set(store, "cover", new Cover(f.header.minLatitude, f.header.minLongitude, f.header.maxLatitude, f.header.maxLongitude,
                f.header.minZoom));
        set(store, "state", MapStore.State.READY);
        core.settings().set(MapKeys.ONLINE, false);
        core.settings().set(MapKeys.LAST_ZOOM, 160L);
        core.settings().set(MapKeys.LAST_LATITUDE, Math.round(Mercator.latitude(t.y / WORLD) * 1e3));
        core.settings().set(MapKeys.LAST_LONGITUDE, Math.round(Mercator.longitude(t.x / WORLD) * 1e3));
        return t;
    }

    private static void set(Object o, String name, Object value) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, value);
    }

    /** The car stands in the middle of the town, or drives. @param course NaN while it is unknown */
    public void drive(View screen, float course, boolean stale) {
        MapPanel panel = Stage.find(screen, MapPanel.class);
        for (int i = 0; i < 3; i++) {
            panel.onFix(new Fix(Mercator.latitude(y / WORLD), Mercator.longitude(x / WORLD), Float.isNaN(course) ? 0 : 13,
                    course, 4, Core.elapsed()));
        }
        panel.onState(stale ? PositionSource.State.SEARCHING : PositionSource.State.FIXED);
    }
}
