/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.InsetDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** One of the names above the big place: a sign and its word. The chosen one is a raised key in the sunken field. */
@SuppressLint("ViewConstructor")
final class PageName extends LinearLayout {
    /** From the edge of the field to the key, in dp. The finger may touch there too. */
    private static final int INSET = 4;
    private static final int KEY_RADIUS = 10;

    private final Palette palette;
    private final int icon;
    private final boolean first;
    private final boolean last;
    private final ImageView sign;
    private final TextView word;
    private boolean chosen;
    /** Radar is not watching: its sign is crossed out, and the voice says so. */
    private boolean off;

    /** @param first at the left end of the field; between two names there is no room */
    PageName(Context c, Palette p, int iconRes, int titleRes, boolean first, boolean last, Runnable onTap) {
        super(c);
        this.first = first;
        this.last = last;
        palette = p;
        icon = iconRes;
        setGravity(Gravity.CENTER);
        sign = Ui.sign(c, iconRes, p.textDim, 28, null);
        addView(sign);
        word = Ui.text(c, p.textDim, 21);
        word.setText(titleRes);
        word.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        word.setIncludeFontPadding(false);
        word.setSingleLine(true);
        word.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Ui.dp(c, 9);
        addView(word, lp);
        setFocusable(true);
        setOnClickListener(v -> onTap.run());
        show();
    }

    /** Changes in place, so that a screen reader stays where it is. "Selected" is spoken by Android. */
    void state(boolean chosen, boolean off) {
        if (chosen == this.chosen && off == this.off) return;
        this.chosen = chosen;
        this.off = off;
        show();
    }

    private void show() {
        Context c = getContext();
        word.setTextColor(chosen ? palette.text : palette.textDim);
        sign.setImageResource(off ? R.drawable.info_radar_off : icon);
        sign.setImageTintList(ColorStateList.valueOf(chosen && !off ? palette.accentText : palette.textDim));
        int inset = Ui.dp(c, INSET);
        setBackground(new InsetDrawable(chosen ? Ui.key(c, palette, palette.key0, palette.key1, KEY_RADIUS)
                // Half of it below: a key keeps the rest for its shadow.
                : Ui.touchArea(c, 0, palette.text, KEY_RADIUS), first ? inset : 0, inset, last ? inset : 0, inset / 2));
        // An inset drawable brings its own padding.
        // The sign weighs less than the word, so the middle of the two looks right a little further left. The key of the last name
        // ends before the view does, so there is more of it.
        setPadding(0, Ui.dp(c, 2), Ui.dp(c, last && !first ? 18 : 14), 0);
        setSelected(chosen);
        setContentDescription(off ? c.getString(R.string.info_radar_off) : word.getText());
    }
}
