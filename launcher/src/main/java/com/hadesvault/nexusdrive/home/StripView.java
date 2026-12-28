/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StatusBoard;
import com.hadesvault.nexusdrive.core.Ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Top line of the home screen: clock, date, car name, connection icons, and the minute scale. */
final class StripView extends View {
    private static final int GPS = 0;
    private static final int OBD = 1;
    private static final int NET = 2;
    private static final int BLUETOOTH = 3;
    private static final int EXTRA = 4;
    private static final int ICONS = 5;

    private final TextPaint clockPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] marks = new float[MinuteScale.MARKS * 4];
    /** Icons that are on now, else null. Order: GPS, OBD, network, Bluetooth, extra. */
    private final Drawable[] icons = new Drawable[ICONS];
    private final StatusBoard.Level[] levels = new StatusBoard.Level[ICONS];
    private final String[] spoken = new String[ICONS];
    private final int iconSize;

    private Palette palette;
    private String clock = "";
    private String date = "";
    private String name = "";
    private CharSequence shownDate = "";
    private CharSequence shownName = "";
    private float dateX;
    private float nameX;
    private float baseline;
    private int minute;

    StripView(Context c, Palette p) {
        super(c);
        iconSize = Ui.dp(c, 26);
        clockPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockPaint.setFontFeatureSettings("tnum");
        linePaint.setStrokeWidth(Math.max(1, Ui.dp(c, 1.5f)));
        palette(p);
        tick();
    }

    void palette(Palette p) {
        palette = p;
        clockPaint.setColor(p.text);
        textPaint.setColor(p.textDim);
        for (int i = 0; i < icons.length; i++) tint(i);
        invalidate();
    }

    void name(String text) {
        if (name.equals(text)) return;
        name = text;
        arrange();
    }

    /** Reads the clock again. */
    void tick() {
        Calendar now = Calendar.getInstance();
        Date d = now.getTime();
        boolean is24 = android.text.format.DateFormat.is24HourFormat(getContext());
        clock = new SimpleDateFormat(is24 ? "HH:mm" : "h:mm a", Locale.ENGLISH).format(d);
        date = new SimpleDateFormat("EEE d MMM", Locale.ENGLISH).format(d);
        minute = now.get(Calendar.MINUTE);
        arrange();
    }

    void status(StatusBoard board, Connections connections) {
        Context c = getContext();
        StatusBoard.Level gps = board.get(StatusBoard.Light.GPS);
        StatusBoard.Level obd = board.get(StatusBoard.Light.OBD);
        icon(GPS, R.drawable.home_gps, gps, c.getString(R.string.home_status_gps, c.getString(word(gps))));
        icon(OBD, R.drawable.home_plug, obd, c.getString(R.string.home_status_obd, c.getString(word(obd))));
        Connections.Net net = connections.net();
        boolean wifi = net == Connections.Net.WIFI;
        icon(NET, wifi ? R.drawable.home_wifi : R.drawable.home_mobile, on(net != Connections.Net.NONE),
                c.getString(wifi ? R.string.home_status_wifi : net == Connections.Net.BLUETOOTH
                        ? R.string.home_status_net_bluetooth : R.string.home_status_mobile));
        icon(BLUETOOTH, R.drawable.home_bluetooth, on(connections.bluetooth()),
                c.getString(R.string.home_status_bluetooth));
        StatusBoard.Extra extra = board.extra();
        icon(EXTRA, extra.iconRes, extra.level, extra.words);
        arrange();
    }

    private static StatusBoard.Level on(boolean on) {
        return on ? StatusBoard.Level.ON : StatusBoard.Level.OFF;
    }

    private static int word(StatusBoard.Level level) {
        switch (level) {
            case ON:
                return R.string.home_level_on;
            case WAITING:
                return R.string.home_level_waiting;
            case ERROR:
                return R.string.home_level_error;
            default:
                return R.string.home_level_off;
        }
    }

    private void icon(int at, int res, StatusBoard.Level level, String words) {
        levels[at] = level;
        spoken[at] = words;
        icons[at] = level == StatusBoard.Level.OFF ? null : getContext().getDrawable(res).mutate();
        tint(at);
    }

    private void tint(int at) {
        if (icons[at] == null) return;
        boolean waiting = levels[at] == StatusBoard.Level.WAITING;
        icons[at].setTint(waiting ? palette.textDim : palette.text);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    /** All text and places are worked out here, so that drawing only draws. */
    private void arrange() {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;
        Context c = getContext();
        int gap = Ui.dp(c, 16);
        float tall = Ui.dp(c, 8);
        float text = h - tall - Ui.dp(c, 4);
        clockPaint.setTextSize(Math.min(Ui.sp(c, 40), text * 0.92f));
        textPaint.setTextSize(Math.min(Ui.sp(c, 20), text * 0.6f));
        baseline = (text + clockPaint.getTextSize() * 0.72f) / 2;
        MinuteScale.lines(marks, w, h, Ui.dp(c, 4), tall, linePaint.getStrokeWidth());

        float right = w;
        for (int i = icons.length - 1; i >= 0; i--) {
            if (icons[i] == null) continue;
            int x = Math.round(right) - iconSize;
            int y = Math.round((text - iconSize) / 2);
            icons[i].setBounds(x, y, x + iconSize, y + iconSize);
            right = x - gap * 0.75f;
        }
        dateX = clockPaint.measureText(clock) + gap;
        shownDate = fit(date, right - dateX);
        float dateEnd = dateX + textPaint.measureText(shownDate, 0, shownDate.length()) + gap * 1.5f;
        shownName = fit(name, right - dateEnd);
        nameX = right - textPaint.measureText(shownName, 0, shownName.length());

        StringBuilder words = new StringBuilder(clock).append(", ").append(date);
        for (int i = 0; i < spoken.length; i++) {
            if (icons[i] != null) words.append(", ").append(spoken[i]);
        }
        setContentDescription(words);
        invalidate();
    }

    /** Leaves the text out when only a few letters of it would fit. */
    private CharSequence fit(String text, float room) {
        if (room < textPaint.getTextSize() * 3) return "";
        return TextUtils.ellipsize(text, textPaint, room, TextUtils.TruncateAt.END);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawText(clock, 0, baseline, clockPaint);
        canvas.drawText(shownDate, 0, shownDate.length(), dateX, baseline, textPaint);
        canvas.drawText(shownName, 0, shownName.length(), nameX, baseline, textPaint);
        for (int i = 0; i < icons.length; i++) {
            Drawable d = icons[i];
            if (d == null) continue;
            d.draw(canvas);
            // Shape as well as colour tells the state: a ring means waiting, a filled dot means a fault.
            if (levels[i] == StatusBoard.Level.WAITING
                    || levels[i] == StatusBoard.Level.ERROR) dot(canvas, d, levels[i]);
        }
        int lit = MinuteScale.lit(minute) * 4;
        linePaint.setColor(palette.line);
        canvas.drawLines(marks, lit, marks.length - lit, linePaint);
        linePaint.setColor(palette.accent);
        canvas.drawLines(marks, 0, lit, linePaint);
    }

    private void dot(Canvas canvas, Drawable d, StatusBoard.Level level) {
        float r = iconSize * 0.17f;
        float x = d.getBounds().right - r;
        float y = d.getBounds().bottom - r;
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(palette.background);
        canvas.drawCircle(x, y, r * 1.6f, dotPaint);
        boolean fault = level == StatusBoard.Level.ERROR;
        dotPaint.setColor(fault ? palette.danger : palette.textDim);
        if (!fault) {
            dotPaint.setStyle(Paint.Style.STROKE);
            dotPaint.setStrokeWidth(r * 0.5f);
        }
        canvas.drawCircle(x, y, r, dotPaint);
    }
}
