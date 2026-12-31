/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A sentence and, if wanted, one action. In a card that is too low for a button, the whole card is the button and its
 * label stands below the sentence as plain coloured text, so that nothing is cut off. Made by Ui.message().
 */
@SuppressLint("ViewConstructor")
final class MessageView extends LinearLayout {
    private final TextView sentence;
    /** Null without an action. */
    private final TextView button;
    private final TextView label;
    private final int pad;
    private final int little;
    private final int ripple;
    private int fittedWidth = -1;
    private int fittedHeight = -1;
    private boolean low;

    MessageView(Context c, Palette p, int textColor, CharSequence text, CharSequence action, Runnable onTap) {
        super(c);
        pad = Ui.dp(c, Ui.GAP);
        little = Ui.dp(c, Ui.GAP / 4f);
        ripple = p.text;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setPadding(pad, pad, pad, pad);
        sentence = Ui.text(c, textColor, Ui.TEXT_MIN);
        sentence.setText(text);
        sentence.setGravity(Gravity.CENTER);
        sentence.setEllipsize(TextUtils.TruncateAt.END);
        addView(sentence, wrap(0));
        if (action == null) {
            button = null;
            label = null;
            return;
        }
        button = Ui.button(c, p, action, false, onTap);
        addView(button, wrap(pad));
        label = Ui.text(c, p.accentText, Ui.TEXT_MIN);
        label.setText(action);
        label.setSingleLine();
        label.setVisibility(GONE);
        addView(label, wrap(0));
        setOnClickListener(v -> {
            if (low) onTap.run();
        });
        setClickable(false);
    }

    private static LayoutParams wrap(int top) {
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = top;
        return lp;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        boolean limited = MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED
                && MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED;
        if (limited && (w != fittedWidth || h != fittedHeight)) {
            fittedWidth = w;
            fittedHeight = h;
            roomy(true);
            if (!fit(w - 2 * pad, h - 2 * pad)) {
                roomy(false);
                fit(w - 2 * little, h - 2 * little);
            }
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    /** In a very low card the text comes closer to the edges, so that it need not be cut. */
    private void roomy(boolean on) {
        int p = on ? pad : little;
        if (getPaddingTop() == p) return;
        setPadding(p, p, p, p);
        sentence.setIncludeFontPadding(on);
        if (label != null) label.setIncludeFontPadding(on);
    }

    /**
     * Chooses between button and coloured label, then gives the sentence the lines that are left.
     *
     * @return false when the sentence is cut
     */
    private boolean fit(int width, int height) {
        sentence.setMaxLines(Integer.MAX_VALUE);
        int text = high(sentence, width);
        int below = 0;
        if (button != null) {
            int full = high(button, width) + pad;
            low = text + full > height;
            button.setVisibility(low ? GONE : VISIBLE);
            label.setVisibility(low ? VISIBLE : GONE);
            setClickable(low);
            setFocusable(low);
            setForeground(low ? Ui.touchArea(getContext(), 0, ripple) : null);
            below = low ? high(label, width) : full;
        }
        if (text + below <= height) return true;
        sentence.setMaxLines(Math.max(1, (height - below) / Math.max(1, sentence.getLineHeight())));
        return false;
    }

    private static int high(View v, int width) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        return v.getMeasuredHeight();
    }
}
