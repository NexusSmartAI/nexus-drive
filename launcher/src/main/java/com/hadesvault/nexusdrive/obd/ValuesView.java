/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.hadesvault.nexusdrive.core.Material;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.home.Dial;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** Up to four live values of the car, each on its own dial. The dials and their signs are in the picture behind the screen. */
@SuppressLint("ViewConstructor")
final class ValuesView extends View {
    private final Palette palette;
    private final Consumer<Still> still;
    private List<Metric> metrics = Collections.emptyList();
    private Dial[] dials = {};

    ValuesView(Context c, Palette p, Consumer<Still> still) {
        super(c);
        palette = p;
        this.still = still;
        setFocusable(true);
        setForeground(Ui.touchArea(c, 0, p.text));
    }

    void metrics(List<Metric> list) {
        if (metrics.equals(list)) return;
        metrics = list;
        dials = new Dial[Math.min(DialRow.MOST, list.size())];
        for (int i = 0; i < dials.length; i++) dials[i] = new Dial(getContext(), palette, true, 30);
        place();
        still.accept(new Faces(getContext(), list));
        invalidate();
    }

    /** Takes the values from the board. Draws again only when one has changed. */
    void update(LinkBoard board, long now, Units u) {
        boolean changed = false;
        for (int i = 0; i < dials.length; i++) {
            Metric m = metrics.get(i);
            changed |= show(i, board.value(m, now), u);
        }
        if (changed) invalidate();
    }

    /** @param value in metric units, or NaN */
    boolean show(int i, double value, Units u) {
        Metric m = metrics.get(i);
        DialFace face = DialFace.of(m);
        int unit = m.unitRes(value, u);
        return dials[i].set(m.format(value, u), unit == 0 ? "" : getContext().getString(unit),
                face == null ? Float.NaN : face.part(value));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        place();
    }

    private void place() {
        if (getWidth() == 0) return;
        DialRow row = new DialRow(dials.length, getWidth(), getHeight(), getResources().getDisplayMetrics().density);
        for (int i = 0; i < dials.length; i++) dials[i].place(row.x(i), row.y, i < row.count ? row.radius : 0, Dial.OPEN);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (Dial d : dials) d.draw(canvas);
    }

    /** What never moves. The signs are read on the main thread; the drawing runs in the background. */
    private static final class Faces implements Still {
        private final List<Metric> metrics;
        private final Drawable[] signs;
        private final String[] words;

        Faces(Context c, List<Metric> list) {
            metrics = list;
            int n = Math.min(DialRow.MOST, list.size());
            signs = new Drawable[n];
            words = new String[n];
            for (int i = 0; i < n; i++) {
                DialFace face = DialFace.of(list.get(i));
                if (face != null && face.sign != 0) signs[i] = c.getDrawable(face.sign).mutate();
                words[i] = c.getString(face == null || face.word == 0 ? list.get(i).titleRes : face.word);
            }
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Faces && ((Faces) o).metrics.equals(metrics);
        }

        @Override
        public int hashCode() {
            return metrics.hashCode();
        }

        @Override
        public void draw(Material m, int w, int h) {
            DialRow row = new DialRow(words.length, w, h, m.dp);
            for (int i = 0; i < row.count; i++) {
                if (i > 0) m.upright(row.column * i, row.y - 52 * row.k, 104 * row.k);
                Dial.bake(m, row.x(i), row.y, row.radius, Dial.OPEN);
                Dial.bakeSign(m, row.x(i), row.y, row.radius, signs[i], words[i]);
            }
        }
    }
}
