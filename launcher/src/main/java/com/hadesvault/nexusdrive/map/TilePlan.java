/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.core.Theme;

import java.util.Arrays;

/** Works out which tiles cover the screen, nearest to the middle first. Allocates nothing. */
final class TilePlan {
    static final int MAX_TILES = 160;

    final long[] keys = new long[MAX_TILES];
    private final double[] distances = new double[MAX_TILES];
    int count;
    int zoom;

    /**
     * @param anchorX  where the centre of the camera is on the screen
     * @param maxTiles more than this does not fit into the cache; a coarser level is used then
     * @param minZoom  first level with data in the file
     */
    void compute(MapCamera camera, int width, int height, float anchorX, float anchorY, int tilePixels,
                 int maxTiles, int minZoom, Theme theme) {
        int most = Math.min(maxTiles, MAX_TILES);
        count = 0;
        if (width <= 0 || height <= 0 || most <= 0) return;
        zoom = Math.min((int) Math.round(camera.zoom), TileKey.MAX_ZOOM);
        // Slightly before the first level with data, enlarge or shrink its tiles instead of showing nothing.
        if (zoom < minZoom && minZoom - zoom <= 1) zoom = minZoom;
        while (zoom >= minZoom && zoom >= 0) {
            if (fill(camera, width, height, anchorX, anchorY, tilePixels, most, theme)) return;
            zoom--;
        }
        count = 0;
    }

    private boolean fill(MapCamera camera, int width, int height, float anchorX, float anchorY, int tilePixels,
                         int most, Theme theme) {
        count = 0;
        int side = 1 << zoom;
        double size = camera.world(tilePixels) / side;
        double r = Math.toRadians(camera.bearing);
        double cos = Math.cos(r);
        double sin = Math.sin(r);
        // The middle of the screen and the half size of the area around it, in tiles.
        double mx = width / 2.0 - anchorX;
        double my = height / 2.0 - anchorY;
        double middleX = camera.x * side + (mx * cos - my * sin) / size;
        double middleY = camera.y * side + (mx * sin + my * cos) / size;
        double halfX = (Math.abs(cos) * width + Math.abs(sin) * height) / 2 / size;
        double halfY = (Math.abs(sin) * width + Math.abs(cos) * height) / 2 / size;
        int left = (int) Math.max(0, Math.floor(middleX - halfX));
        int right = (int) Math.min(side - 1, Math.floor(middleX + halfX));
        int top = (int) Math.max(0, Math.floor(middleY - halfY));
        int bottom = (int) Math.min(side - 1, Math.floor(middleY + halfY));
        if (right < left || bottom < top) return true;
        if ((long) (right - left + 1) * (bottom - top + 1) > 4L * MAX_TILES) return false;
        // Half the size of a turned tile, measured along the screen.
        double reach = size / 2 * (Math.abs(cos) + Math.abs(sin));
        for (int ty = top; ty <= bottom; ty++) {
            for (int tx = left; tx <= right; tx++) {
                double dx = (tx + 0.5 - middleX) * size;
                double dy = (ty + 0.5 - middleY) * size;
                double sx = dx * cos + dy * sin;
                double sy = dy * cos - dx * sin;
                if (Math.abs(sx) >= width / 2.0 + reach || Math.abs(sy) >= height / 2.0 + reach) continue;
                if (count == most) return false;
                add(TileKey.of(zoom, tx, ty, theme), dx * dx + dy * dy);
            }
        }
        return true;
    }

    /** @return where the tile with the middle of the camera stands in keys, or -1 */
    int under(MapCamera camera) {
        double side = 1 << zoom;
        int x = (int) (camera.x * side);
        int y = (int) (camera.y * side);
        for (int i = 0; i < count; i++) {
            if (TileKey.x(keys[i]) == x && TileKey.y(keys[i]) == y) return i;
        }
        return -1;
    }

    /**
     * Whether a sentence is better than the map. Far out a small country fills only the middle of the picture, and that is
     * still a map; at the edge of the file the half with the map is worth seeing too.
     */
    static boolean nothing(int blank, int count, boolean middleBlank) {
        return middleBlank && blank * 2 > count;
    }

    private void add(long key, double distance) {
        int at = count++;
        while (at > 0 && distances[at - 1] > distance) {
            distances[at] = distances[at - 1];
            keys[at] = keys[at - 1];
            at--;
        }
        distances[at] = distance;
        keys[at] = key;
    }

    void clear() {
        count = 0;
        Arrays.fill(keys, 0);
    }
}
