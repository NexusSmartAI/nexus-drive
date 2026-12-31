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
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.StatusBoard;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.TimeZone;

/**
 * The top bar of the home screen, on the ground without a tile: the time left of the ring of the speed, the date right of it,
 * and the signs of the connections at the end. It is drawn again only for a new minute or another state.
 */
final class StripView extends View {
    private static final float CLOCK_SP = 34;
    private static final float DATE_SP = 20;
    private static final float ICON_DP = 26;
    /** From the middle of one sign to the next. */
    private static final float PITCH_DP = 40;
    /** The height in the drawing, and the line on which clock and date stand. */
    private static final float HEIGHT = 62;
    private static final float BASE = 45;
    private static final float ICON_MIDDLE = 34;
    private static final int GPS = 2;
    private static final int OBD = 1;
    private static final int NET = 3;
    private static final int BLUETOOTH = 4;
    private static final int EXTRA = 0;
    static final int ICONS = 5;

    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ClockText clock = new ClockText();
    /** Signs that are on now, else null, from the left to the right: extra, OBD, GPS, network, Bluetooth. */
    private final Drawable[] icons = new Drawable[ICONS];
    private final StatusBoard.Level[] levels = new StatusBoard.Level[ICONS];
    private final String[] spoken = new String[ICONS];
    private final int iconSize;
    private final int pitch;

    /** The picture that each icon was made from, 0 for none. */
    private final int[] made = new int[ICONS];
    private Palette palette;
    private int clockX;
    private int dateX = -1;
    private int end;
    private float baseline;
    private float dateLeft;
    private boolean dateFits;

    StripView(Context c, Palette p) {
        super(c);
        iconSize = Ui.dp(c, ICON_DP);
        pitch = Ui.dp(c, PITCH_DP);
        clockPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        clockPaint.setFontFeatureSettings("tnum");
        clock.set(System.currentTimeMillis(), TimeZone.getDefault());
        palette(p);
    }

    void palette(Palette p) {
        palette = p;
        clockPaint.setColor(p.text);
        datePaint.setColor(p.strip);
        for (Drawable d : icons) {
            if (d != null) d.setTint(p.strip);
        }
        invalidate();
    }

    /**
     * Where the parts begin, seen from the left end of the bar. With the driver on the right the tiles change sides, so clock
     * and date do too.
     *
     * @param dateX -1 for right after the clock
     * @param end   where the last sign ends
     */
    void place(int clockX, int dateX, int end) {
        if (clockX == this.clockX && dateX == this.dateX && end == this.end) return;
        this.clockX = clockX;
        this.dateX = dateX;
        this.end = end;
        arrange();
        invalidate();
    }

    /** Reads the clock again. @return true when a new minute has begun */
    boolean tick(long utcMillis) {
        boolean minute = clock.set(utcMillis, TimeZone.getDefault());
        if (minute) {
            arrange();
            speak();
            invalidate();
        }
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
        arrange();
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
        if (made[at] == wanted) return;
        made[at] = wanted;
        icons[at] = wanted == 0 ? null : getContext().getDrawable(wanted).mutate();
        if (icons[at] != null) icons[at].setTint(palette.strip);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        int h = getHeight();
        if (h == 0) return;
        float k = Math.min(1, h / (float) Ui.dp(getContext(), HEIGHT));
        clockPaint.setTextSize(Ui.sp(getContext(), CLOCK_SP) * k);
        clockPaint.setLetterSpacing(-0.5f / CLOCK_SP);
        datePaint.setTextSize(Math.max(Ui.sp(getContext(), DATE_SP) * k, Ui.sp(getContext(), Ui.TEXT_MIN)));
        baseline = h * BASE / HEIGHT;
        int left = end;
        int y = Math.round(h * ICON_MIDDLE / HEIGHT - iconSize / 2f);
        for (int i = icons.length - 1; i >= 0; i--) {
            if (icons[i] == null) continue;
            icons[i].setBounds(left - iconSize, y, left, y + iconSize);
            left -= pitch;
        }
        dateLeft = dateX >= 0 ? dateX
                : clockX + clockPaint.measureText(clock.text, 0, ClockText.LENGTH) + Ui.dp(getContext(), 20);
        // The signs come first. The date is the only thing here that can also be found elsewhere.
        dateFits = dateLeft + datePaint.measureText(clock.date) <= left + pitch - iconSize - Ui.dp(getContext(), Ui.GAP);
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
        canvas.drawText(clock.text, 0, ClockText.LENGTH, clockX, baseline, clockPaint);
        if (dateFits) canvas.drawText(clock.date, dateLeft, baseline, datePaint);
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
        dotPaint.setColor(fault ? palette.danger : palette.strip);
        if (!fault) {
            dotPaint.setStyle(Paint.Style.STROKE);
            dotPaint.setStrokeWidth(r * 0.5f);
        }
        canvas.drawCircle(x, y, r, dotPaint);
    }
}
