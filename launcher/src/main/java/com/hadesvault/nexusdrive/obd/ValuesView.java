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

/**
 * Up to four values for the widget: side by side in a low card, else two by two. All have the same size, so that they read
 * as one row. Drawing allocates nothing.
 */
final class ValuesView extends View {
    private static final int MOST = 4;
    static final int LEAST_COLUMN_DP = 80;
    private static final int NARROW_COLUMN_DP = 110;

    private final TextPaint label = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint figure = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint unit = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int gap;

    private List<Metric> metrics = Collections.emptyList();
    /** How many places have a title. */
    private int filled;
    private boolean changed;
    private final String[] titles = new String[MOST];
    private final String[] shortTitles = new String[MOST];
    private final String[] values = new String[MOST];
    private final String[] units = new String[MOST];
    private float size;
    /** Between a figure and its unit. */
    private float space;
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
        int[] names = new int[Math.min(MOST, list.size())];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).titleRes;
        titles(names);
    }

    /** For values that are not from the car: string resources, then text() for each and fresh(). */
    void titles(int[] names) {
        filled = Math.min(MOST, names.length);
        for (int i = 0; i < MOST; i++) {
            titles[i] = i < filled ? getResources().getString(names[i]) : null;
            values[i] = null;
            units[i] = "";
        }
        arrange();
    }

    /** @param unitRes 0 for none */
    void text(int at, String text, int unitRes) {
        String unitText = unitRes == 0 ? "" : getResources().getString(unitRes);
        if (text.equals(values[at]) && unitText.equals(units[at])) return;
        values[at] = text;
        units[at] = unitText;
        changed = true;
    }

    /** Draws again, but only when a text has changed. */
    void fresh() {
        if (!changed) return;
        changed = false;
        fit();
        invalidate();
    }

    /** Takes the values from the board. Draws again only when a text has changed. */
    void update(LinkBoard board, long now, Units u) {
        for (int i = 0; i < Math.min(MOST, metrics.size()); i++) {
            Metric m = metrics.get(i);
            double v = board.value(m, now);
            text(i, m.format(v, u), m.unitRes(v, u));
        }
        fresh();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        int w = getWidth() - 2 * gap;
        int h = getHeight() - gap;
        count = filled;
        if (w <= 0 || h <= 0 || count == 0) {
            invalidate();
            return;
        }
        int leastH = (int) (label.getTextSize() * 2.6f);
        // Four values side by side fit into the narrowest card of a landscape screen of 800x480.
        int leastW = Ui.dp(getContext(), LEAST_COLUMN_DP);
        int mostRows = Math.max(1, h / leastH);
        int mostColumns = Math.max(1, w / leastW);
        // As close to a square as fits: 1, 2 or 4 columns.
        columns = count == 1 ? 1 : w > 3.2f * h ? count : w < 0.8f * h && mostRows >= count ? 1 : 2;
        columns = Math.min(columns, mostColumns);
        rows = Math.min(mostRows, (count + columns - 1) / columns);
        count = Math.min(count, rows * columns);
        float room = w / (float) columns - gap / 2f;
        // A long name makes all names a little narrower; only then it is cut.
        label.setTextScaleX(1);
        float widest = 0;
        for (int i = 0; i < count; i++) widest = Math.max(widest, label.measureText(titles[i]));
        if (widest > room) label.setTextScaleX(Math.max(0.7f, room / widest));
        for (int i = 0; i < count; i++) {
            shortTitles[i] = TextUtils.ellipsize(titles[i], label, room, TextUtils.TruncateAt.END).toString();
        }
        fit();
        invalidate();
    }

    /** Finds the largest size at which every value fits into its cell with its unit. */
    private void fit() {
        if (count == 0 || getWidth() <= 2 * gap) return;
        float least = label.getTextSize();
        float wanted = Math.max(least,
                Math.min(Ui.sp(getContext(), 56), (getHeight() - gap) / (float) rows - least * 1.6f));
        figure.setTextSize(wanted);
        // Room for four figures in any case, so that the size does not change when 990 becomes 1010.
        float four = figure.measureText("0000");
        size = wanted;
        for (int i = 0; i < count; i++) {
            if (values[i] == null) continue;
            float cell = (getWidth() - 2 * gap) / (float) columns;
            boolean narrow = cell < Ui.dp(getContext(), NARROW_COLUMN_DP);
            space = narrow ? gap / 4f : gap / 2f;
            float room = cell - unit.measureText(units[i]) - (narrow ? 3 * space : 4 * space);
            float needed = Math.max(four, figure.measureText(values[i]));
            if (needed > room && room > 0) size = Math.min(size, wanted * room / needed);
        }
        figure.setTextSize(size);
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
            // Label and figure together stand in the middle of the cell.
            float labelH = label.getTextSize() * 1.25f;
            float top = middle - (labelH + size * 0.85f) / 2;
            canvas.drawText(shortTitles[i], x, top + label.getTextSize() * 0.9f, label);
            float base = top + labelH + size * 0.78f;
            canvas.drawText(values[i], x, base, figure);
            canvas.drawText(units[i], x + figure.measureText(values[i]) + space, base, unit);
        }
    }
}
