/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Draws a scene into a bitmap. One thread only; paints and paths are reused. */
final class TilePainter {
    private final Canvas canvas = new Canvas();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int tilePixels;

    TilePainter(int tilePixels) {
        this.tilePixels = tilePixels;
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        path.setFillType(Path.FillType.EVEN_ODD);
    }

    void draw(Bitmap bitmap, Scene scene, MapColors colors, int zoom) {
        canvas.setBitmap(bitmap);
        try {
            canvas.drawColor(colors.land);
            int n = scene.shapes();
            int i = 0;
            for (; i < n && Scene.kind(scene.order[i]).type == Kind.Type.AREA; i++) {
                fill.setColor(colors.fill(Scene.kind(scene.order[i])));
                build(scene, (int) scene.order[i], true);
                canvas.drawPath(path, fill);
            }
            while (i < n) {
                int layer = Scene.layer(scene.order[i]);
                int end = i;
                while (end < n && Scene.layer(scene.order[end]) == layer) end++;
                // First all edges of a layer, then all roads, so that crossings look open.
                if (zoom >= 11) lines(scene, i, end, colors, zoom, true);
                lines(scene, i, end, colors, zoom, false);
                i = end;
            }
        } finally {
            canvas.setBitmap(null);
        }
    }

    private void lines(Scene scene, int from, int to, MapColors colors, int zoom, boolean edges) {
        Kind last = null;
        for (int i = from; i < to; i++) {
            Kind kind = Scene.kind(scene.order[i]);
            if (edges && kind.type != Kind.Type.ROAD) continue;
            if (kind != last) {
                float width = kind.width(zoom, tilePixels);
                if (edges) width += Math.max(1.2f, width * 0.22f) + tilePixels / 256f;
                stroke.setStrokeWidth(width);
                stroke.setColor(edges ? colors.edge(kind) : colors.fill(kind));
                // Flat ends for edges, otherwise they would cover the road that goes on.
                stroke.setStrokeCap(edges ? Paint.Cap.BUTT : Paint.Cap.ROUND);
                last = kind;
            }
            build(scene, (int) scene.order[i], false);
            canvas.drawPath(path, stroke);
        }
    }

    private void build(Scene scene, int shape, boolean close) {
        path.rewind();
        float[] p = scene.points;
        int part = shape == 0 ? 0 : scene.shapeEnds[shape - 1];
        int at = part == 0 ? 0 : scene.partEnds[part - 1];
        for (; part < scene.shapeEnds[shape]; part++) {
            int end = scene.partEnds[part];
            path.moveTo(p[at], p[at + 1]);
            for (at += 2; at < end; at += 2) path.lineTo(p[at], p[at + 1]);
            if (close) path.close();
        }
    }
}
