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
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewParent;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.Units;
import com.hadesvault.nexusdrive.home.LitArc;

import java.util.function.Consumer;

/**
 * What changes in the card of the speed: the number, its light on the ring, a warning on the side of the car that Radar has
 * named, and the direction of travel. The ring itself is in the picture behind the screen, see SpeedStill. Everything that
 * onDraw needs is made before.
 */
final class SpeedView extends View {
    /** The light goes from the lower left over the top to the lower right. */
    private static final float START = -135;
    private static final float RANGE = 270;
    private static final float RING = 84;
    /** Half of a warning, in degrees. */
    private static final float HALF = 44;
    /** Radius of the field in the ring. */
    private static final float FACE = 74;

    private final Palette palette;
    private final Consumer<Still> still;
    private final LitArc light;
    private final Paint number = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letter = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint warning = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chevron = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = Shapes.path("M0-54l8.500 15q-8.500-3.500-17 0z");
    private final Path point = Shapes.path("M3.500-7.500L-4 0l7.500 7.500");
    private final String[] directions;
    private final RectF ring = new RectF();
    private RingPlan plan;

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
        light = new LitArc(p);
        directions = getResources().getStringArray(R.array.obd_directions);
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        for (Paint t : new Paint[]{number, letter, label}) t.setTextAlign(Paint.Align.CENTER);
        number.setTypeface(medium);
        number.setFontFeatureSettings("tnum");
        number.setColor(p.text);
        letter.setTypeface(medium);
        for (Paint line : new Paint[]{warning, shade, chevron}) {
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
        boolean changed = light.set(part > 0 ? part : Float.NaN);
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
        light.set(Float.NaN);
        speed = Units.DASH;
        step = Heading.UNKNOWN;
        words = lines;
        fit();
        action(tap);
        setContentDescription(spoken);
        invalidate();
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
        light.dim(!Float.isNaN(side));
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
        float middle = (b - t) / 2f;
        float tile = b - t;
        for (ViewParent p = getParent(); p instanceof View; p = p.getParent()) {
            // Home says where the tile lies, because the ring is higher.
            if (!(((View) p).getTag() instanceof Rect)) continue;
            Rect front = (Rect) ((View) p).getTag();
            middle = front.exactCenterY();
            tile = front.height();
            break;
        }
        plan = new RingPlan(r - l, b - t, getResources().getDisplayMetrics().density, middle, tile);
        float k = plan.k;
        light.place(plan.x, plan.y, RING * k, 10 * k, START, RANGE);
        ring.set(plan.x - RING * k, plan.y - RING * k, plan.x + RING * k, plan.y + RING * k);
        warning.setStrokeWidth(18 * k);
        fit();
        shine();
        still.accept(new SpeedStill(middle, tile));
    }

    private void fit() {
        if (plan == null) return;
        float k = plan.k;
        number.setTextSize((speed.length() > 2 ? 76 : 94) * k);
        number.setLetterSpacing(-2.5f * k / number.getTextSize());
        label.setTextScaleX(1);
        label.setTextSize(Math.max(Ui.sp(getContext(), Ui.TEXT_MIN), (words == null ? 18 : 20) * k));
        if (words != null) {
            float wide = 0;
            for (String s : words) wide = Math.max(wide, label.measureText(s));
            float room = 126 * k;
            if (wide > room) label.setTextScaleX(Math.max(0.75f, room / wide));
        }
        letter.setColor(step < 0 ? palette.textDim : palette.text);
        boolean two = step >= 0 && directions[step].length() > 1;
        letter.setTextSize((two ? 32 : 38) * plan.compass);
    }

    private void shine() {
        if (plan == null || Float.isNaN(side)) return;
        float r = RING * plan.k;
        // The gradient goes from the upper to the lower end of the lit part.
        double turn = Math.toRadians(side);
        float up = side == 0 ? -1 : side == 180 ? (float) Math.cos(Math.toRadians(HALF)) : -(float) Math.sin(Math.toRadians(HALF));
        float down = side == 0 ? -(float) Math.cos(Math.toRadians(HALF)) : side == 180 ? 1 : -up;
        warning.setShader(new LinearGradient(0, plan.y + up * r, 0, plan.y + down * r, danger ? palette.danger0 : palette.warn0,
                danger ? palette.danger1 : palette.warn1, Shader.TileMode.CLAMP));
        chevron.setColor(danger ? palette.onDanger : palette.onWarn);
        pointX = plan.x + r * (float) Math.sin(turn);
        pointY = plan.y - r * (float) Math.cos(turn);
    }

    private float pointX;
    private float pointY;

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (words != null) invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (plan == null) return;
        light.draw(canvas);
        if (!Float.isNaN(side)) drawWarning(canvas);
        drawFace(canvas);
        if (plan.compass > 0) drawCompass(canvas);
    }

    private void drawWarning(Canvas canvas) {
        float from = side - 90 - HALF;
        float k = plan.k;
        // Three wide lines look like a soft shadow. A real one would have to be blurred now, and the light must not wait.
        canvas.save();
        canvas.translate(0, 3 * k);
        for (int i = 0; i < 3; i++) {
            shade.setStrokeWidth((29 - 4.5f * i) * k);
            shade.setColor(0x26000000);
            canvas.drawArc(ring, from, 2 * HALF, false, shade);
        }
        canvas.restore();
        canvas.drawArc(ring, from, 2 * HALF, false, warning);
        canvas.save();
        canvas.translate(pointX, pointY);
        canvas.scale(k, k);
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
                canvas.drawCircle(x, y, FACE * k, fill);
            }
            label.setColor(isClickable() ? palette.accentText : palette.textDim);
            float line = label.getTextSize() * 1.3f;
            float base = y + label.getTextSize() * 0.36f - line * (words.length - 1) / 2;
            for (int i = 0; i < words.length; i++) canvas.drawText(words[i], x, base + i * line, label);
            return;
        }
        if (speed.equals(Units.DASH)) {
            fill.setColor(palette.textDim);
            canvas.drawRoundRect(x - 23 * k, y - 8.5f * k, x + 23 * k, y + 0.5f * k, 4.5f * k, 4.5f * k, fill);
        } else {
            canvas.drawText(speed, x - k, y + 29 * k, number);
        }
        label.setColor(palette.textDim);
        // In a very small ring the unit does not get smaller with the rest, so it has to move out of the way of the number.
        float base = Math.max(55 * k, 29 * k + label.getTextSize() * 0.95f);
        canvas.drawText(unit, x, y + base, label);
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
        fill.setColor(palette.accent);
        canvas.drawPath(arrow, fill);
        canvas.restore();
        canvas.drawText(directions[step], plan.compassX + (letter.getTextSize() < 34 * k ? 0 : 2 * k),
                plan.compassY + letter.getTextSize() * 0.355f, letter);
    }
}
