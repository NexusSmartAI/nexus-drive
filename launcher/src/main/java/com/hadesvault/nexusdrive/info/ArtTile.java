/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * A card that is one drawing with a hairline and words below. The drawing belongs to the picture behind the screen, see Still;
 * only the words are here, and the whole card answers to a tap.
 */
@SuppressLint("ViewConstructor")
abstract class ArtTile extends ViewGroup {
    /** From the edge of the card to words and hairline, in dp. */
    static final int SIDE = 20;
    final Palette palette;

    ArtTile(Context c, Palette p, Runnable onTap) {
        super(c);
        palette = p;
        setBackground(Ui.touchArea(c, 0, p.text));
        setFocusable(true);
        setOnClickListener(v -> onTap.run());
    }

    /** One line in the middle of the card. It is not read out by itself: the card says all in one sentence. */
    final TextView words(int color, float sp, boolean strong) {
        TextView t = Ui.text(getContext(), color, sp);
        t.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(t);
        return t;
    }

    static void set(TextView t, CharSequence words) {
        if (!TextUtils.equals(t.getText(), words)) t.setText(words);
    }

    /** Measures and places it with its letters standing on this line, over the width of the card less the edges. */
    final void on(TextView t, int baseline, int edge) {
        int w = Math.max(0, getWidth() - 2 * edge);
        t.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        Paint.FontMetricsInt m = t.getPaint().getFontMetricsInt();
        int top = baseline + m.ascent;
        t.layout(edge, top, edge + w, top + t.getMeasuredHeight());
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        // Android wants every child measured before it is placed.
        measureChildren(MeasureSpec.makeMeasureSpec(w, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        setMeasuredDimension(w, MeasureSpec.getSize(heightSpec));
    }

    final void square(View v, int left, int top, int size) {
        int exactly = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
        v.measure(exactly, exactly);
        v.layout(left, top, left + size, top + size);
    }

    /** Changes only what is different, because a change asks for another layout. */
    static void see(View v, boolean on) {
        int wanted = on ? VISIBLE : GONE;
        if (v.getVisibility() != wanted) v.setVisibility(wanted);
    }

    final int dp(float dp) {
        return Ui.dp(getContext(), dp);
    }
}
