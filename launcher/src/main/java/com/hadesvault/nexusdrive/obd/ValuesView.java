/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Up to four values for the widget, as large as the place allows. Drawing allocates nothing. */
final class ValuesView extends View {
    private static final int MOST = 4;

    private final TextPaint label = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint figure = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint unit = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int gap;

    private List<Metric> metrics = Collections.emptyList();
    private final String[] titles = new String[MOST];
    private final String[] shortTitles = new String[MOST];
    private final String[] values = new String[MOST];
    private final String[] units = new String[MOST];
    private final float[] sizes = new float[MOST];
    private int count;
    private int columns = 1;
    private int rows = 1;

    ValuesView(Context c, Palette p) {
        super(c);
        gap = Ui.dp(c, Ui.GAP);
        label.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        unit.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        figure.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        figure.setFontFeatureSettings("tnum");
        colors(p);
    }

    void colors(Palette p) {
        label.setColor(p.textDim);
        unit.setColor(p.textDim);
        figure.setColor(p.text);
        invalidate();
    }

    void metrics(List<Metric> list) {
        if (metrics.equals(list)) return;
        metrics = list;
        for (int i = 0; i < MOST; i++) {
            titles[i] = i < list.size() ? getResources().getString(list.get(i).titleRes) : null;
            values[i] = null;
        }
        arrange();
    }

    /** Takes the values from the board. Draws again only when a text has changed. */
    void update(LinkBoard board, long now, Units u) {
        boolean changed = false;
        for (int i = 0; i < Math.min(MOST, metrics.size()); i++) {
            Metric m = metrics.get(i);
            double v = board.value(m, now);
            String text = m.format(v, u);
            int res = m.unitRes(v, u);
            String unitText = res == 0 ? "" : getResources().getString(res);
            if (text.equals(values[i]) && Objects.equals(unitText, units[i])) continue;
            values[i] = text;
            units[i] = unitText;
            fit(i);
            changed = true;
        }
        if (changed) invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        int w = getWidth() - 2 * gap;
        int h = getHeight() - gap;
        count = Math.min(MOST, metrics.size());
        if (w <= 0 || h <= 0 || count == 0) {
            invalidate();
            return;
        }
        int leastH = (int) (label.getTextSize() * 2.6f);
        int leastW = Ui.dp(getContext(), 80);
        int mostRows = Math.max(1, h / leastH);
        int mostColumns = Math.max(1, w / leastW);
        // As close to a square as fits: 1, 2 or 4 columns.
        columns = count == 1 ? 1 : w > 3.2f * h ? count : w < 0.8f * h && mostRows >= count ? 1 : 2;
        columns = Math.min(columns, mostColumns);
        rows = Math.min(mostRows, (count + columns - 1) / columns);
        count = Math.min(count, rows * columns);
        for (int i = 0; i < count; i++) {
            shortTitles[i] = TextUtils.ellipsize(titles[i], label, w / (float) columns - gap / 2f,
                    TextUtils.TruncateAt.END).toString();
            fit(i);
        }
        invalidate();
    }

    /** Finds the largest size at which value and unit fit into the cell. */
    private void fit(int i) {
        if (values[i] == null || getWidth() <= 2 * gap) return;
        float room = (getWidth() - 2 * gap) / (float) columns - gap / 2f - unit.measureText(units[i]) - gap / 2f;
        float size = Math.max(label.getTextSize(),
                Math.min(Ui.sp(getContext(), 56), (getHeight() - gap) / (float) rows - label.getTextSize() * 1.6f));
        figure.setTextSize(size);
        float needed = figure.measureText(values[i]);
        sizes[i] = needed > room && room > 0 ? size * room / needed : size;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (count == 0) return;
        float cellW = (getWidth() - 2 * gap) / (float) columns;
        float cellH = (getHeight() - gap) / (float) rows;
        for (int i = 0; i < count; i++) {
            float x = gap + cellW * (i % columns);
            float middle = gap / 2f + cellH * (i / columns) + cellH / 2;
            if (values[i] == null) continue;
            figure.setTextSize(sizes[i]);
            // Label and figure together stand in the middle of the cell.
            float labelH = label.getTextSize() * 1.25f;
            float top = middle - (labelH + sizes[i] * 0.85f) / 2;
            canvas.drawText(shortTitles[i], x, top + label.getTextSize() * 0.9f, label);
            float base = top + labelH + sizes[i] * 0.78f;
            canvas.drawText(values[i], x, base, figure);
            canvas.drawText(units[i], x + figure.measureText(values[i]) + gap / 2f, base, unit);
        }
    }
}
