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

/** Small building blocks that give all screens the same look. */
public final class Ui {
    /** Smallest text in the driving view, in sp. */
    public static final int TEXT_MIN = 18;
    /** Smallest touch target, in dp. */
    public static final int TOUCH = 64;
    public static final int GAP = 12;
    /** Corners of tiles and pictures, in dp. */
    public static final int RADIUS = 20;
    /** Corners of keys and sunken fields, in dp. */
    public static final int KEY_RADIUS = 14;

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

    /**
     * A tile for a page that scrolls, so that it cannot be part of the picture behind the screen: its face and the light on
     * its edge, without a soft shadow. Where nothing scrolls, use Material.tile() in a Still.
     */
    public static Drawable tile(Context c, Palette p) {
        // Over a landscape the ground shines through a little, as in the baked tile.
        float share = p.land == null ? 1 : 0.8f;
        return face(c, Palette.part(p.tile0, share), Palette.part(p.tile1, share), RADIUS);
    }

    /** The same, when a tap on the whole tile does something. */
    public static Drawable touchTile(Context c, Palette p) {
        return ripple(c, tile(c, p), p.text, RADIUS);
    }

    /** A raised key that answers to touch. The colours are pairs of Palette, such as key0 and key1. */
    public static Drawable key(Context c, Palette p, int top, int bottom, int radius) {
        GradientDrawable under = area(c, 0x40000000, radius);
        LayerDrawable all = new LayerDrawable(new Drawable[]{under, face(c, top, bottom, radius)});
        // The shadow lies inside the bounds, so that no neighbour has to leave room for it.
        all.setLayerInset(0, 0, dp(c, 2), 0, 0);
        all.setLayerInset(1, 0, 0, 0, dp(c, 2));
        return ripple(c, all, p.text, radius);
    }

    /** A sunken field, for example behind answers that stand side by side. */
    public static Drawable well(Context c, Palette p, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Palette.mix(p.well0, 0xFF000000, 0.25f), p.well0, p.well1});
        d.setCornerRadius(dp(c, radius));
        d.setStroke(dp(c, 1), 0x12FFFFFF);
        return d;
    }

    private static Drawable face(Context c, int top, int bottom, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        d.setCornerRadius(dp(c, radius));
        d.setStroke(dp(c, 1), 0x1CFFFFFF);
        return d;
    }

    /** An area that answers to touch. */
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

    /** @param strong true for the one main thing on the screen */
    public static TextView button(Context c, Palette p, CharSequence label, boolean strong, Runnable onTap) {
        TextView t = text(c, strong ? p.onAccent : p.text, TEXT_MIN);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, TOUCH));
        t.setMinWidth(dp(c, TOUCH));
        t.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), dp(c, 8));
        t.setBackground(strong ? key(c, p, p.main0, p.main1, KEY_RADIUS) : key(c, p, p.mapKey0, p.mapKey1, KEY_RADIUS));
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
     * Behind one of several answers. They stand side by side in a well(); the chosen one is a raised key in it, so that it can
     * be told by its shape and not only by its colour.
     */
    public static Drawable answerArea(Context c, Palette p, boolean chosen) {
        return chosen ? key(c, p, p.key0, p.key1, 11) : touchArea(c, 0, p.text, 11);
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
