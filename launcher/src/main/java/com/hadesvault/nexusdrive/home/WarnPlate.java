/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.RadarNews;
import com.hadesvault.nexusdrive.core.Shapes;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * The warning of Radar in its own words, over the map. On its own page Radar draws the plate itself. It comes and goes at
 * once. The view is larger than the plate, so that a longer text needs no new layout; only the plate answers to a finger.
 */
@SuppressLint("ViewConstructor")
final class WarnPlate extends View {
    /** Heights with one and with two lines, in dp. */
    static final int HEIGHT = 56;
    static final int HIGH = 76;
    /** Room for the shadow around the plate, in dp. */
    static final int AROUND = 24;
    private static final int TEXT = 24;
    private static final int LEAST_TEXT = 20;

    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressed = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = Shapes.path("M9 0H-9M-2-7.500L-9.500 0l7.500 7.500");
    private final RectF plate = new RectF();
    private Palette palette;
    private String words = "";
    private RadarNews.Side side = RadarNews.Side.UNKNOWN;
    private boolean danger;
    private String first = "";
    private String second = "";
    private float middle;
    private float signX;
    private float textX;

    WarnPlate(Context c, Palette p, Runnable tap) {
        super(c);
        palette = p;
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Ui.dp(c, 1));
        edge.setColor(0x66FFFFFF);
        shade.setColor(0x12000000);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setStrokeWidth(3.2f);
        setOnClickListener(v -> tap.run());
        setVisibility(GONE);
    }

    void palette(Palette p) {
        palette = p;
        arrange();
        invalidate();
    }

    /** @param middle of the plate when there is room, seen from the left end of this view */
    void middle(float middle) {
        if (middle == this.middle) return;
        this.middle = middle;
        arrange();
        invalidate();
    }

    /** @param words as Radar has sent them, so in its language; empty hides the plate */
    void set(RadarNews.Side side, boolean danger, String words) {
        int wanted = words.isEmpty() ? GONE : VISIBLE;
        if (getVisibility() != wanted) setVisibility(wanted);
        if (words.isEmpty() || side == this.side && danger == this.danger && words.equals(this.words)) return;
        this.side = side;
        this.danger = danger;
        this.words = words;
        setContentDescription(words);
        arrange();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        if (getWidth() == 0 || words.isEmpty()) return;
        Context c = getContext();
        float around = Ui.dp(c, AROUND);
        float most = getWidth() - 2 * around;
        boolean sign = side != RadarNews.Side.UNKNOWN;
        text.setTextSize(Ui.sp(c, TEXT));
        text.setTextScaleX(1);
        float wide = text.measureText(words);
        // As in the drawing, or with less room beside the words.
        float before = Ui.dp(c, sign ? 71 : 33);
        float after = Ui.dp(c, 33);
        float signAt = Ui.dp(c, 45);
        if (before + wide + after > most) {
            before = Ui.dp(c, sign ? 46 : 16);
            after = Ui.dp(c, 16);
            signAt = Ui.dp(c, 25);
            for (int size = TEXT; size > LEAST_TEXT && before + wide + after > most; ) {
                text.setTextSize(Ui.sp(c, --size));
                wide = text.measureText(words);
            }
        }
        float room = most - before - after;
        first = words;
        second = "";
        if (wide > room) {
            int cut = split(words, room);
            first = words.substring(0, cut).trim();
            second = TextUtils.ellipsize(words.substring(cut).trim(), text, room, TextUtils.TruncateAt.END).toString();
            wide = Math.min(room, Math.max(text.measureText(first), text.measureText(second)));
        }
        float width = before + wide + after;
        float height = Ui.dp(c, second.isEmpty() ? HEIGHT : HIGH);
        // In the middle of the car if possible, else as near to it as the keys of the map allow.
        float left = Math.max(around, Math.min(getWidth() - around - width, middle - width / 2));
        plate.set(left, getHeight() - around - height, left + width, getHeight() - around);
        signX = left + signAt;
        textX = left + before;
        face.setShader(new LinearGradient(0, plate.top, 0, plate.bottom, danger ? palette.danger0 : palette.warn0,
                danger ? palette.danger1 : palette.warn1, Shader.TileMode.CLAMP));
        int ink = danger ? palette.onDanger : palette.onWarn;
        text.setColor(ink);
        pen.setColor(ink);
        pressed.setColor(Palette.alpha(ink, 48));
    }

    /** Where the second line begins: after the last word that fits, or in the middle of one that is too long. */
    private int split(String s, float room) {
        int fits = Math.max(1, text.breakText(s, true, room, null));
        int space = s.lastIndexOf(' ', fits);
        return space > 0 ? space : fits;
    }

    @Override
    @SuppressLint("ClickableViewAccessibility") // The click itself is the one of View.
    public boolean onTouchEvent(MotionEvent e) {
        // Beside the plate the finger means the map.
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float more = Math.max(0, Ui.dp(getContext(), Ui.TOUCH) - plate.height()) / 2;
            if (e.getX() < plate.left || e.getX() > plate.right || e.getY() < plate.top - more || e.getY() > plate.bottom + more) {
                return false;
            }
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dp = edge.getStrokeWidth();
        float r = 14 * dp;
        // Plain areas, one above the other, look like a soft shadow. Nothing here waits for a blurred one.
        for (int i = 0; i < 9; i++) {
            float out = (15 - 3 * i) * dp;
            canvas.drawRoundRect(plate.left - out, plate.top - out + 8 * dp, plate.right + out, plate.bottom + out + 8 * dp,
                    Math.max(dp, r + out), Math.max(dp, r + out), shade);
        }
        canvas.drawRoundRect(plate, r, r, face);
        float in = dp / 2;
        canvas.drawRoundRect(plate.left + in, plate.top + in, plate.right - in, plate.bottom - in, r - in, r - in, edge);
        float y = plate.centerY();
        if (side != RadarNews.Side.UNKNOWN) {
            canvas.save();
            canvas.translate(signX, y);
            canvas.scale(1.1f * dp, 1.1f * dp);
            canvas.rotate(turn(side));
            canvas.drawPath(arrow, pen);
            canvas.restore();
        }
        float base = y + text.getTextSize() * 0.355f;
        if (second.isEmpty()) {
            canvas.drawText(first, textX, base, text);
        } else {
            float half = text.getTextSize() * 0.62f;
            canvas.drawText(first, textX, base - half, text);
            canvas.drawText(second, textX, base + half, text);
        }
        if (isPressed() || isFocused()) canvas.drawRoundRect(plate, r, r, pressed);
    }

    /** The arrow is drawn to the left. */
    private static float turn(RadarNews.Side side) {
        switch (side) {
            case FRONT: return 90;
            case RIGHT: return 180;
            case REAR: return -90;
            default: return 0;
        }
    }
}
