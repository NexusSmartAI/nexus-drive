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
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;

/** Small building blocks that give all screens the same look. */
public final class Ui {
    /** Smallest text in the driving view, in sp. */
    public static final int TEXT_MIN = 18;
    /** Smallest touch target, in dp. */
    public static final int TOUCH = 64;
    public static final int GAP = 12;
    /** Corners of tiles and pictures, in dp. */
    public static final int RADIUS = 20;
    /** Corners of keys and answers, in dp. */
    public static final int KEY_RADIUS = 17;
    private static final int TICK = 24;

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

    /** A plain area with the round corners of a tile. */
    public static Drawable area(Context c, int color) {
        return area(c, color, RADIUS);
    }

    /** @param radius of the corners, in dp */
    public static GradientDrawable area(Context c, int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    /** A tile that answers to touch. */
    public static Drawable touchArea(Context c, int color, int rippleColor) {
        return touchArea(c, color, rippleColor, RADIUS);
    }

    /** @param radius of the corners, in dp */
    public static Drawable touchArea(Context c, int color, int rippleColor, int radius) {
        return ripple(c, area(c, color, radius), rippleColor, radius);
    }

    private static Drawable ripple(Context c, Drawable content, int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(Palette.alpha(color, 48)), content, area(c, 0xFFFFFFFF, radius));
    }

    /** @param strong true for the one main action, in the accent colour */
    public static TextView button(Context c, Palette p, CharSequence label, boolean strong, Runnable onTap) {
        TextView t = text(c, strong ? p.onAccent : p.text, TEXT_MIN);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, TOUCH));
        t.setMinWidth(dp(c, TOUCH));
        t.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), dp(c, 8));
        t.setBackground(touchArea(c, strong ? p.accent : p.raised, strong ? p.onAccent : p.text, KEY_RADIUS));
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
        v.setBackground(touchArea(c, 0, p.text, KEY_RADIUS));
        v.setFocusable(true);
        v.setOnClickListener(x -> onTap.run());
        return v;
    }

    /**
     * Behind one of several answers. The chosen one has a fill, a frame and a tick at the upper right, so that it can be told
     * without its colour. The others have a thin frame only.
     */
    public static Drawable answerArea(Context c, Palette p, boolean chosen) {
        GradientDrawable box = area(c, chosen ? p.chosen : 0, KEY_RADIUS);
        box.setStroke(dp(c, chosen ? 3 : 2), chosen ? p.accent : p.line);
        if (!chosen) return ripple(c, box, p.text, KEY_RADIUS);
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(p.accent);
        Drawable tick = c.getDrawable(R.drawable.core_tick).mutate();
        tick.setTint(p.onAccent);
        LayerDrawable all = new LayerDrawable(new Drawable[]{box, round, tick});
        for (int i = 1; i <= 2; i++) {
            all.setLayerGravity(i, Gravity.TOP | Gravity.RIGHT);
            all.setLayerSize(i, dp(c, TICK), dp(c, TICK));
            all.setLayerInset(i, 0, dp(c, 8), dp(c, 8), 0);
        }
        return ripple(c, all, p.text, KEY_RADIUS);
    }

    /**
     * One of several answers side by side: a picture, and its word below. The caller gives the size.
     *
     * @param picture in its own colours; null: the word stands in the middle
     */
    public static View answer(Context c, Palette p, Drawable picture, CharSequence label, boolean chosen, Runnable onTap) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setMinimumWidth(dp(c, TOUCH));
        v.setMinimumHeight(dp(c, TOUCH));
        v.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        if (picture != null) {
            ImageView image = new ImageView(c);
            image.setImageDrawable(picture);
            image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            v.addView(image, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        }
        TextView t = text(c, chosen ? p.text : p.textDim, 19);
        if (chosen) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        v.addView(t);
        v.setBackground(answerArea(c, p, chosen));
        v.setContentDescription(label);
        // Android says "selected" then.
        v.setSelected(chosen);
        v.setFocusable(true);
        v.setOnClickListener(x -> onTap.run());
        return v;
    }

    /**
     * A sign that cannot be touched by itself.
     *
     * @param size        in dp; the signs are drawn on 24 units
     * @param description spoken text; null only when a word beside it says the same
     */
    public static ImageView sign(Context c, int iconRes, int color, float size, CharSequence description) {
        ImageView v = new ImageView(c);
        v.setImageResource(iconRes);
        v.setImageTintList(ColorStateList.valueOf(color));
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setLayoutParams(new ViewGroup.LayoutParams(dp(c, size), dp(c, size)));
        if (description == null) v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        else v.setContentDescription(description);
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
