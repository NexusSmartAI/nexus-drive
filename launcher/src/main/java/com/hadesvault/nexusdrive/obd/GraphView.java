/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

/** The last two minutes of one value. A pause in the readings stays visible as a gap. */
final class GraphView extends View {
    private final Paint curve = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lines = new Paint();
    private final Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int pad;

    private final long[] times = new long[History.SIZE];
    private final float[] values = new float[History.SIZE];
    private final float[] strokes = new float[4 * History.SIZE];
    private final GraphScale scale = new GraphScale();
    private int strokeCount;
    private int count;
    private long now;
    private String titleText = "";
    private String highText = "";
    private String lowText = "";
    private final String spanText;
    private final String emptyText;

    GraphView(Context c, Palette p) {
        super(c);
        pad = Ui.dp(c, Ui.GAP);
        curve.setColor(p.accent);
        curve.setStrokeWidth(Ui.dp(c, 3));
        curve.setStrokeCap(Paint.Cap.ROUND);
        lines.setColor(p.line);
        lines.setStrokeWidth(Math.max(1, Ui.dp(c, 1)));
        title.setColor(p.text);
        title.setTextSize(Ui.sp(c, 20));
        label.setColor(p.textDim);
        label.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        spanText = c.getString(R.string.obd_graph_span);
        emptyText = c.getString(R.string.obd_graph_empty);
    }

    void update(Metric m, LinkBoard board, Units units, long now) {
        this.now = now;
        count = board.history(now - History.SPAN_MS, times, values);
        String name = getResources().getString(m.titleRes);
        if (!name.equals(titleText)) {
            titleText = name;
            setContentDescription(name);
        }
        if (scale.fit(values, count, m.kind.leastSpan)) {
            highText = m.format(scale.high, units);
            lowText = m.format(scale.low, units);
        }
        trace();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        trace();
    }

    private float top() {
        return pad + title.getTextSize() * 1.4f;
    }

    private float bottom() {
        return getHeight() - pad - label.getTextSize() * 1.4f;
    }

    /** Works out the line pieces, so that drawing only has to draw. */
    private void trace() {
        strokeCount = 0;
        float width = getWidth() - 2f * pad;
        float height = bottom() - top();
        if (count == 0 || width <= 0 || height <= 0) return;
        float lastX = 0;
        float lastY = 0;
        for (int i = 0; i < count; i++) {
            float x = pad + width * (1 - (now - times[i]) / (float) History.SPAN_MS);
            float y = bottom() - height * scale.place(values[i]);
            if (i > 0 && times[i] - times[i - 1] <= History.GAP_MS) {
                strokes[strokeCount++] = lastX;
                strokes[strokeCount++] = lastY;
                strokes[strokeCount++] = x;
                strokes[strokeCount++] = y;
            }
            lastX = x;
            lastY = y;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float right = getWidth() - pad;
        canvas.drawText(titleText, pad, pad + title.getTextSize() * 0.9f, title);
        if (bottom() <= top()) return;
        canvas.drawLine(pad, top(), right, top(), lines);
        canvas.drawLine(pad, bottom(), right, bottom(), lines);
        float under = getHeight() - pad;
        if (count == 0) {
            canvas.drawText(emptyText, pad, under, label);
            return;
        }
        canvas.drawLines(strokes, 0, strokeCount, curve);
        canvas.drawText(highText, pad, top() + label.getTextSize() * 1.1f, label);
        canvas.drawText(lowText, pad, under, label);
        canvas.drawText(spanText, right - label.measureText(spanText), under, label);
    }
}
