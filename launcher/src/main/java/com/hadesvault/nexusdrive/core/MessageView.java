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
    private final int ripple;
    private int fittedWidth = -1;
    private int fittedHeight = -1;
    private boolean low;

    MessageView(Context c, Palette p, CharSequence text, CharSequence action, Runnable onTap) {
        super(c);
        pad = Ui.dp(c, Ui.GAP);
        ripple = p.text;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setPadding(pad, pad, pad, pad);
        sentence = Ui.text(c, p.textDim, Ui.TEXT_MIN);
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
        label = Ui.text(c, p.accent, Ui.TEXT_MIN);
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
            fit(w - 2 * pad, h - 2 * pad);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    /** Chooses between button and coloured label, then gives the sentence the lines that are left. */
    private void fit(int width, int height) {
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
        if (text + below > height) {
            sentence.setMaxLines(Math.max(1, (height - below) / Math.max(1, sentence.getLineHeight())));
        }
    }

    private static int high(View v, int width) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width), MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        return v.getMeasuredHeight();
    }
}
