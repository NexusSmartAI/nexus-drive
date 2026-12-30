/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

/** Small building blocks that give all screens the same look. */
public final class Ui {
    /** Smallest text in the driving view, in sp. */
    public static final int TEXT_MIN = 18;
    /** Smallest touch target, in dp. */
    public static final int TOUCH = 64;
    public static final int GAP = 12;
    public static final int RADIUS = 16;

    private Ui() {
    }

    public static int dp(Context c, float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, c.getResources().getDisplayMetrics()));
    }

    public static float sp(Context c, float sp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, c.getResources().getDisplayMetrics());
    }

    public static TextView text(Context c, int color, float sp) {
        TextView t = new TextView(c);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    /** Large figures that keep their width, so that the number does not jump. */
    public static TextView figure(Context c, int color, float sp) {
        TextView t = text(c, color, sp);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setFontFeatureSettings("tnum");
        t.setIncludeFontPadding(false);
        t.setMaxLines(1);
        return t;
    }

    /** A plain area with round corners. */
    public static Drawable area(Context c, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, RADIUS));
        return d;
    }

    /** An area that answers to touch. */
    public static Drawable touchArea(Context c, int color, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(Palette.alpha(rippleColor, 48)), area(c, color),
                area(c, 0xFFFFFFFF));
    }

    /** @param strong true for the one main action, in the accent colour */
    public static TextView button(Context c, Palette p, CharSequence label, boolean strong, Runnable onTap) {
        TextView t = text(c, strong ? p.onAccent : p.text, TEXT_MIN);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, TOUCH));
        t.setMinWidth(dp(c, TOUCH));
        t.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), dp(c, 8));
        t.setBackground(touchArea(c, strong ? p.accent : p.raised, strong ? p.onAccent : p.text));
        t.setFocusable(true);
        t.setOnClickListener(v -> onTap.run());
        return t;
    }

    /** @param description spoken text for the icon; never leave it out */
    public static ImageView iconButton(Context c, Palette p, int iconRes, CharSequence description, Runnable onTap) {
        ImageView v = new ImageView(c);
        v.setImageResource(iconRes);
        v.setImageTintList(ColorStateList.valueOf(p.text));
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setContentDescription(description);
        v.setMinimumWidth(dp(c, TOUCH));
        v.setMinimumHeight(dp(c, TOUCH));
        v.setBackground(touchArea(c, 0, p.text));
        v.setFocusable(true);
        v.setOnClickListener(x -> onTap.run());
        return v;
    }

    /**
     * The common card content for "something is missing": a sentence and, if button is not null, one action.
     * It fits any card from 200x120 dp up.
     */
    public static View message(Context c, Palette p, CharSequence sentence, CharSequence button, Runnable onTap) {
        return message(c, p, p.textDim, sentence, button, onTap);
    }

    /** The same over a picture, with a colour for the sentence that can be read there. */
    public static View message(Context c, Palette p, int textColor, CharSequence sentence, CharSequence button,
            Runnable onTap) {
        return new MessageView(c, p, textColor, sentence, button, onTap);
    }
}
