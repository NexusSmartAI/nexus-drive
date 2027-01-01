/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;

import java.util.function.Consumer;

/**
 * What changes in the card of the speed: the number, its light in the groove of the dial, a warning on the side of the car that
 * Radar has named, and the direction of travel. The dial itself is in the picture behind the screen, see SpeedStill. Everything
 * that onDraw needs is made before.
 */
final class SpeedView extends View {
    /** How far a warning goes around one end of the dial, in degrees. */
    private static final float AROUND = 124;
    /** A known speed is never invisible, in dp. */
    private static final float LEAST = 3;
    /** The smallest unit of the speed: it has to fit into the gap of the groove. */
    private static final int LEAST_UNIT = 15;

    private final Palette palette;
    private final Consumer<Still> still;
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint warning = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chevron = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = Shapes.path("M0-50l8 14q-8-3.300-16 0z");
    private final Path point = Shapes.path("M3.500-7.500L-4 0l7.500 7.500");
    private final String[] directions;
    /** The lit part of the groove, and the part with a warning. */
    private final Path lit = new Path();
    private final Path band = new Path();
    private SpeedPlan plan;
    /** Share of the scale; NaN for no light. */
    private float part = Float.NaN;

    private String speed = Units.DASH;
    private String unit = "";
    /** One or two lines in place of the number, or null. */
    private String[] words;
    private int step = Heading.UNKNOWN;
    /** Middle of the warning in degrees, 0 is the front of the car; NaN for none. */
    private float side = Float.NaN;
    private boolean danger;

    /** @param still gets what never moves, when the size is known */
    SpeedView(Context c, Palette p, Consumer<Still> still) {
        super(c);
        palette = p;
        this.still = still;
        directions = getResources().getStringArray(R.array.obd_directions);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        for (Paint t : new Paint[]{number, letter, label}) t.setTextAlign(Paint.Align.CENTER);
        number.setTypeface(medium);
        label.setTypeface(medium);
        number.setFontFeatureSettings("tnum");
        number.setColor(p.text);
        letter.setTypeface(medium);
        for (Paint line : new Paint[]{light, warning, shade, chevron}) {
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setStrokeJoin(Paint.Join.ROUND);
        }
        chevron.setStrokeWidth(3.4f);
    }

    /**
     * @param speed  ready text, or a dash
     * @param part   share of the scale, 0 to 1; NaN when the speed is unknown
     * @param step   of the compass, or Heading.UNKNOWN
     * @param spoken the whole card in words
     */
    void set(String speed, String unit, float part, int step, String spoken) {
        // A standing car has no light: the least arc would look like a speed.
        boolean changed = light(part > 0 ? part : Float.NaN);
        if (!speed.equals(this.speed) || !unit.equals(this.unit) || step != this.step || words != null) {
            this.speed = speed;
            this.unit = unit;
            this.step = step;
            words = null;
            changed = true;
            fit();
        }
        action(null);
        if (!changed) return;
        setContentDescription(spoken);
        invalidate();
    }

    /** What is missing, in place of the number. @param lines at most two short ones. @param tap null for none */
    void words(String[] lines, String spoken, Runnable tap) {
        light(Float.NaN);
        speed = Units.DASH;
        step = Heading.UNKNOWN;
        words = lines;
        fit();
        action(tap);
        setContentDescription(spoken);
        invalidate();
    }

    /** @return whether this can be seen: a step of less than one pixel is left out */
    private boolean light(float next) {
        if (Float.isNaN(next) && Float.isNaN(part)) return false;
        if (plan != null && Math.abs(next - part) * plan.length() < 1) return false;
        part = next;
        run();
        return true;
    }

    private void run() {
        lit.rewind();
        if (plan == null || Float.isNaN(part)) return;
        groove(lit, plan, Math.max(LEAST * getResources().getDisplayMetrics().density / plan.length(), part));
    }

    /** The groove from its beginning to this share of the scale. */
    static void groove(Path out, SpeedPlan s, float share) {
        float[] p = s.parts(share);
        float r = s.radius;
        float left = s.x - s.straight;
        float right = s.x + s.straight;
        out.moveTo(s.startX(), s.y + r);
        out.lineTo(s.startX() - p[0], s.y + r);
        if (p[1] > 0) out.arcTo(left - r, s.y - r, left + r, s.y + r, 90, p[1], false);
        if (p[2] > 0) out.lineTo(left + p[2], s.y - r);
        if (p[3] > 0) out.arcTo(right - r, s.y - r, right + r, s.y + r, -90, p[3], false);
        if (p[4] > 0) out.lineTo(right - p[4], s.y + r);
    }

    /** Lighter at the upper end, or stepping back while a warning is lit in the same groove. */
    private void burn() {
        if (plan == null) return;
        boolean dim = !Float.isNaN(side);
        light.setStrokeWidth((dim ? 9 : 10) * plan.k);
        light.setColor(dim ? palette.unlit : 0xFF000000);
        light.setShader(dim ? null : new LinearGradient(0, plan.top, 0, plan.top + plan.height, palette.lit0, palette.lit1,
                Shader.TileMode.CLAMP));
    }

    private void action(Runnable tap) {
        if (tap == null && !isClickable()) return;
        setOnClickListener(tap == null ? null : v -> tap.run());
        setClickable(tap != null);
        setFocusable(tap != null);
    }

    /** @param on false: no warning, or Radar has not named a side; then only the plate tells of it */
    void warn(boolean on, RadarNews.Side where, boolean danger) {
        float next = on ? angle(where) : Float.NaN;
        if (Float.compare(next, side) == 0 && danger == this.danger) return;
        side = next;
        this.danger = danger;
        burn();
        shine();
        invalidate();
    }

    /** Sides are those of the car, so they are the same with the driver on the left and on the right. */
    static float angle(RadarNews.Side side) {
        switch (side) {
            case FRONT: return 0;
            case RIGHT: return 90;
            case REAR: return 180;
            case LEFT: return -90;
            default: return Float.NaN;
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (!changed || r <= l || b <= t) return;
        plan = new SpeedPlan(r - l, b - t, getResources().getDisplayMetrics().density);
        run();
        burn();
        fit();
        shine();
        still.accept(SpeedStill.ONE);
    }

    private void fit() {
        if (plan == null) return;
        float k = plan.k;
        number.setTextSize(83 * k);
        number.setLetterSpacing(-2.5f / 83);
        // Three digits in a short dial.
        float most = plan.width - 2 * SpeedPlan.FACE * k - 30 * k;
        float digits = number.measureText(speed);
        if (digits > most) number.setTextSize(83 * k * most / digits);
        label.setTextScaleX(1);
        label.setTextSize(words == null ? Math.max(Ui.sp(getContext(), LEAST_UNIT), 17 * k)
                : Math.max(Ui.sp(getContext(), Ui.TEXT_MIN), 20 * k));
        if (words != null) {
            float wide = 0;
            for (String s : words) wide = Math.max(wide, label.measureText(s));
            float room = plan.width - 2 * SpeedPlan.FACE * k - 24 * k;
            if (wide > room) label.setTextScaleX(Math.max(0.75f, room / wide));
        }
        letter.setColor(step < 0 ? palette.textDim : palette.text);
        boolean two = step >= 0 && directions[step].length() > 1;
        letter.setTextSize((two ? 30 : 36) * plan.compass);
    }

    private void shine() {
        if (plan == null || Float.isNaN(side)) return;
        float r = plan.radius;
        float k = plan.k;
        float ends = plan.straight;
        band.rewind();
        if (side == 0 || side == 180) {
            // The straight part above or below the number. Below it goes over the gap with the unit.
            float y = plan.y + (side == 0 ? -r : r);
            band.moveTo(plan.x - ends, y);
            band.lineTo(plan.x + ends, y);
        } else {
            float x = plan.x + (side < 0 ? -ends : ends);
            band.addArc(x - r, plan.y - r, x + r, plan.y + r, side - 90 - AROUND / 2, AROUND);
        }
        float up = side == 0 ? -r : side == 180 ? r - 8 * k : -r * (float) Math.sin(Math.toRadians(AROUND / 2));
        float down = side == 0 ? 8 * k - r : side == 180 ? r : -up;
        warning.setStrokeWidth(18 * k);
        warning.setShader(new LinearGradient(0, plan.y + up, 0, plan.y + down, danger ? palette.danger0 : palette.warn0,
                danger ? palette.danger1 : palette.warn1, Shader.TileMode.CLAMP));
        chevron.setColor(danger ? palette.onDanger : palette.onWarn);
        // The unit stands in the middle of the lower part, so the sign is beside it, twice.
        beside = side == 180 ? Math.min(ends, 42 * k) : 0;
        pointX = side == 0 || side == 180 ? plan.x : plan.x + (side < 0 ? -ends - r : ends + r);
        pointY = side == 0 ? plan.y - r : side == 180 ? plan.y + r : plan.y;
    }

    private float pointX;
    private float pointY;
    private float beside;

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (words != null) invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (plan == null) return;
        if (!Float.isNaN(part)) canvas.drawPath(lit, light);
        if (!Float.isNaN(side)) drawWarning(canvas);
        drawFace(canvas);
        if (plan.compass > 0) drawCompass(canvas);
    }

    private void drawWarning(Canvas canvas) {
        float k = plan.k;
        // Three wide lines look like a soft shadow. A real one would have to be blurred now, and the light must not wait.
        canvas.save();
        canvas.translate(0, 2 * k);
        for (int i = 0; i < 3; i++) {
            shade.setStrokeWidth((27 - 3.5f * i) * k);
            shade.setColor(0x26000000);
            canvas.drawPath(band, shade);
        }
        canvas.restore();
        canvas.drawPath(band, warning);
        drawPoint(canvas, pointX - beside);
        if (beside > 0) drawPoint(canvas, pointX + beside);
    }

    private void drawPoint(Canvas canvas, float x) {
        canvas.save();
        canvas.translate(x, pointY);
        canvas.scale(0.85f * plan.k, 0.85f * plan.k);
        canvas.rotate(side + 90);
        canvas.drawPath(point, chevron);
        canvas.restore();
    }

    private void drawFace(Canvas canvas) {
        float x = plan.x;
        float y = plan.y;
        float k = plan.k;
        if (words != null) {
            if (isPressed() || isFocused()) {
                fill.setColor(Palette.alpha(palette.text, 48));
                float half = plan.height / 2 - SpeedPlan.FACE * k;
                canvas.drawRoundRect(x - plan.width / 2 + SpeedPlan.FACE * k, y - half, x + plan.width / 2 - SpeedPlan.FACE * k,
                        y + half, half, half, fill);
            }
            label.setColor(isClickable() ? palette.accentText : palette.textDim);
            float line = label.getTextSize() * 1.3f;
            float base = y + label.getTextSize() * 0.36f - line * (words.length - 1) / 2;
            for (int i = 0; i < words.length; i++) canvas.drawText(words[i], x, base + i * line, label);
            return;
        }
        if (speed.equals(Units.DASH)) {
            fill.setColor(palette.textDim);
            canvas.drawRoundRect(x - 23 * k, y - 4.5f * k, x + 23 * k, y + 4.5f * k, 4.5f * k, 4.5f * k, fill);
        } else {
            canvas.drawText(speed, x - 1.5f * k, y + number.getTextSize() * 0.355f, number);
        }
        // In the gap of the groove; on the light of a warning behind the car it is dark.
        label.setColor(side == 180 ? danger ? palette.onDanger : palette.onWarn : palette.strip);
        canvas.drawText(unit, x, y + plan.height / 2 - 6 * k, label);
    }

    private void drawCompass(Canvas canvas) {
        float k = plan.compass;
        if (step < 0) {
            fill.setColor(palette.textDim);
            canvas.drawRoundRect(plan.compassX - 13 * k, plan.compassY - 3 * k, plan.compassX + 13 * k, plan.compassY + 3 * k,
                    3 * k, 3 * k, fill);
            return;
        }
        canvas.save();
        canvas.translate(plan.compassX, plan.compassY);
        canvas.scale(k, k);
        canvas.rotate(step * 45);
        fill.setColor(palette.text);
        canvas.drawPath(arrow, fill);
        canvas.restore();
        canvas.drawText(directions[step], plan.compassX + (letter.getTextSize() < 34 * k ? 0 : 2 * k),
                plan.compassY + letter.getTextSize() * 0.355f, letter);
    }
}
