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
import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StatusBoard;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.TimeZone;

/**
 * The top bar of the home screen: date and time at the left, the icons of the connections at the right.
 * Every character has its own cell, so nothing moves. The two figures of the seconds are a small view of their own: each
 * second only they are drawn again, without a layout and without new memory; the rest waits for a new minute or state.
 */
final class StripView extends ViewGroup {
    static final float CLOCK_SP = 32;
    static final int ICON_DP = 28;
    static final int ICON_GAP_DP = 14;
    private static final int GPS = 0;
    private static final int OBD = 1;
    private static final int NET = 2;
    private static final int BLUETOOTH = 3;
    private static final int EXTRA = 4;
    static final int ICONS = 5;
    /** The seconds begin here in the text. */
    private static final int SECONDS = ClockText.LENGTH - 2;

    private final TextPaint clockPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ClockText clock = new ClockText();
    /** Middle of the cell of each character. */
    private final float[] cells = new float[ClockText.LENGTH];
    /** Icons that are on now, else null. Order: GPS, OBD, network, Bluetooth, extra. */
    private final Drawable[] icons = new Drawable[ICONS];
    private final StatusBoard.Level[] levels = new StatusBoard.Level[ICONS];
    private final String[] spoken = new String[ICONS];
    private final int iconSize;
    private final int iconGap;

    /** The picture that each icon was made from, 0 for none. */
    private final int[] made = new int[ICONS];
    private final Seconds seconds;

    private Palette palette;
    private float baseline;

    private final class Seconds extends View {
        Seconds(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            clockPaint.setColor(palette.text);
            for (int i = SECONDS; i < cells.length; i++) {
                canvas.drawText(clock.text, i, 1, cells[i] - getLeft(), baseline, clockPaint);
            }
        }
    }

    StripView(Context c, Palette p) {
        super(c);
        iconSize = Ui.dp(c, ICON_DP);
        iconGap = Ui.dp(c, ICON_GAP_DP);
        clockPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clock.set(System.currentTimeMillis(), TimeZone.getDefault());
        seconds = new Seconds(c);
        addView(seconds);
        setWillNotDraw(false);
        palette(p);
    }

    void palette(Palette p) {
        palette = p;
        for (int i = 0; i < icons.length; i++) tint(i);
        invalidate();
        seconds.invalidate();
    }

    /** Reads the clock again. @return true when a new minute has begun */
    boolean tick(long utcMillis) {
        boolean minute = clock.set(utcMillis, TimeZone.getDefault());
        if (minute) {
            speak();
            invalidate();
        }
        seconds.invalidate();
        return minute;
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
        placeIcons();
        speak();
        invalidate();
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
        int wanted = level == StatusBoard.Level.OFF ? 0 : res;
        if (made[at] != wanted) icons[at] = wanted == 0 ? null : getContext().getDrawable(wanted).mutate();
        made[at] = wanted;
        tint(at);
    }

    private void tint(int at) {
        if (icons[at] == null) return;
        boolean waiting = levels[at] == StatusBoard.Level.WAITING;
        icons[at].setTint(waiting ? palette.textDim : palette.text);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        // Room for all icons, so that the clock keeps its size when one comes or goes.
        float room = Math.max(1, w - ICONS * (iconSize + iconGap));
        float size = Math.min(Ui.sp(getContext(), CLOCK_SP), h * 0.7f);
        clockPaint.setTextSize(size);
        float wide = cells();
        if (wide > room) {
            clockPaint.setTextSize(size * room / wide);
            cells();
        }
        baseline = h / 2f + clockPaint.getTextSize() * 0.36f;
        placeIcons();
        placeSeconds();
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        placeSeconds();
    }

    /** Over the cells of its two figures. */
    private void placeSeconds() {
        float half = (cells[SECONDS + 1] - cells[SECONDS]) / 2;
        seconds.layout((int) Math.floor(cells[SECONDS] - half), 0, (int) Math.ceil(cells[SECONDS + 1] + half), getHeight());
    }

    /** All digits get the width of the widest one. @return the width of the whole text */
    private float cells() {
        float digit = 0;
        for (char c = '0'; c <= '9'; c++) digit = Math.max(digit, clockPaint.measureText(String.valueOf(c)));
        float x = 0;
        for (int i = 0; i < cells.length; i++) {
            char c = clock.text[i];
            float width = c >= '0' && c <= '9' ? digit : c == ' ' ? digit * 0.8f : clockPaint.measureText(String.valueOf(c));
            cells[i] = x + width / 2;
            x += width;
        }
        return x;
    }

    /** From the right edge. */
    private void placeIcons() {
        int right = getWidth();
        int y = (getHeight() - iconSize) / 2;
        for (int i = icons.length - 1; i >= 0; i--) {
            if (icons[i] == null) continue;
            icons[i].setBounds(right - iconSize, y, right, y + iconSize);
            right -= iconSize + iconGap;
        }
    }

    private void speak() {
        StringBuilder words = new StringBuilder(clock.spoken());
        for (int i = 0; i < spoken.length; i++) {
            if (icons[i] != null) words.append(", ").append(spoken[i]);
        }
        setContentDescription(words);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (int i = 0; i < SECONDS; i++) {
            clockPaint.setColor(i < ClockText.TIME ? palette.textDim : palette.text);
            canvas.drawText(clock.text, i, 1, cells[i], baseline, clockPaint);
        }
        for (int i = 0; i < icons.length; i++) {
            Drawable d = icons[i];
            if (d == null) continue;
            d.draw(canvas);
            // Shape as well as colour tells the state: a ring means waiting, a filled dot means a fault.
            if (levels[i] == StatusBoard.Level.WAITING || levels[i] == StatusBoard.Level.ERROR) dot(canvas, d, levels[i]);
        }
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
