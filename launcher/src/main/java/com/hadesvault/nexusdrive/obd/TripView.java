/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.Fix;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PositionSource;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.home.Dial;

/** What the card shows while no car answers: time, way and average of the present trip, from GPS. It asks for nothing. */
@SuppressLint("ViewConstructor")
final class TripView extends View implements PositionSource.Listener {
    /** Outlives the card. */
    private static final TripMeter TRIP = new TripMeter();
    /** The dial of the time goes round once in twelve hours, as a clock. */
    private static final float ROUND_MINUTES = 720;
    private static final double FULL_SPEED = 160 / 3.6;

    private final WidgetHost host;
    private final Core core;
    private final Dial time;
    private final Dial average;
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unit = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String way = "";
    private String wayUnit = "";
    private TripPlan plan;
    private float wayX;
    private float unitX;
    private float wayY;
    /** Of the number: the same line, except for a dash. */
    private float dashY;
    private final Rect bounds = new Rect();
    private Cancel gps = Cancel.NONE;

    TripView(Context c, WidgetHost host, Palette palette) {
        super(c);
        this.host = host;
        core = host.core();
        time = new Dial(c, palette, false, 30);
        average = new Dial(c, palette, false, 32);
        number.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        number.setFontFeatureSettings("tnum");
        number.setColor(palette.text);
        unit.setColor(palette.textDim);
        setFocusable(true);
        setForeground(Ui.touchArea(c, 0, palette.text));
    }

    /** GPS runs for the speed on the same screen anyway. */
    void begin() {
        gps.cancel();
        gps = core.position().listen(host.guard(this));
        fill();
    }

    void end() {
        gps.cancel();
        gps = Cancel.NONE;
    }

    @Override
    public void onFix(Fix f) {
        TRIP.add(f.latitude, f.longitude, f.speed, f.bearing, f.accuracy, f.elapsedMs);
        fill();
    }

    @Override
    public void onState(PositionSource.State state) {
        // The values of the trip stay true while the position is missing.
    }

    private void fill() {
        Units u = Units.of(core.settings());
        boolean known = TRIP.known();
        show(u, known ? TRIP.minutes(Core.elapsed()) : -1, known ? TRIP.metres() : Double.NaN, TRIP.gaps(), TRIP.average());
    }

    /** @param minutes less than 0 for unknown. @param metres or NaN. @param average metres per second, or NaN */
    void show(Units u, long minutes, double metres, boolean more, double average) {
        host.still(TripStill.of(!Double.isNaN(metres)));
        Context c = getContext();
        String hours = TripMeter.time(minutes);
        int label = u.distanceLabel(metres);
        String distance = (more ? "≥ " : "") + distance(u, metres, label);
        String distanceUnit = c.getString(label);
        String fast = u.speed(average);
        boolean changed = time.set(hours, c.getString(R.string.obd_unit_hours), minutes <= 0 ? Float.NaN : minutes % ROUND_MINUTES / ROUND_MINUTES);
        changed |= this.average.set(fast, c.getString(R.string.frame_average_unit, c.getString(u.speedLabel())),
                (float) (average / FULL_SPEED));
        if (!distance.equals(way) || !distanceUnit.equals(wayUnit)) {
            way = distance;
            wayUnit = distanceUnit;
            arrange();
            changed = true;
        }
        if (!changed) return;
        setContentDescription(c.getString(R.string.frame_trip_spoken, hours, distance, distanceUnit, fast));
        invalidate();
    }

    /** With one decimal up to 100, so that the way grows while the eye is on it; elsewhere whole numbers are enough. */
    private static String distance(Units u, double metres, int label) {
        double large = label == R.string.core_unit_km ? metres / 1000 : label == R.string.core_unit_mi ? metres / 1609.344 : 0;
        return large >= 10 && large < 99.95 ? Units.number(large, 1) : u.distance(metres);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        plan = new TripPlan(w, h, getResources().getDisplayMetrics().density);
        time.place(plan.left, plan.y, plan.radius, Dial.ROUND);
        if (Float.isNaN(plan.right)) average.place(0, 0, 0, Dial.OPEN);
        else average.place(plan.right, plan.y, plan.radius, Dial.OPEN);
        arrange();
    }

    private void arrange() {
        if (plan == null) return;
        float k = plan.k;
        unit.setTextSize(Math.max(20 * k, Ui.sp(getContext(), Ui.TEXT_MIN)));
        number.setTextSize(48 * k);
        number.setLetterSpacing(-0.0096f);
        float space = 7 * k + unit.measureText(wayUnit);
        float wide = number.measureText(way);
        float room = plan.barWidth - space;
        if (wide > room && room > 0) {
            number.setTextSize(number.getTextSize() * room / wide);
            wide = number.measureText(way);
        }
        wayX = plan.middle - (wide + space) / 2;
        unitX = wayX + wide + 7 * k;
        wayY = plan.y - 2 * k;
        dashY = wayY;
        if (!way.equals(Units.DASH)) return;
        // A dash of large letters hangs far above the unit. It belongs beside the middle of it.
        number.getTextBounds(way, 0, way.length(), bounds);
        dashY -= bounds.exactCenterY();
        unit.getTextBounds(wayUnit, 0, wayUnit.length(), bounds);
        dashY += bounds.exactCenterY();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        time.draw(canvas);
        average.draw(canvas);
        canvas.drawText(way, wayX, dashY, number);
        canvas.drawText(wayUnit, unitX, wayY, unit);
    }
}
