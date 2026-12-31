/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The upper edge of every page: back, the name of the page, and the clock. The same place on all of them. */
@SuppressLint("ViewConstructor")
public final class PageHead extends ViewGroup {
    /** In dp. Tiles begin 8 below it. */
    public static final int HEIGHT = 70;
    private static final int BASE = 46;
    private static final long MINUTE_MS = 60_000;

    private final ImageView back;
    private final TextView title;
    private final TextView clock;
    private final SimpleDateFormat format = new SimpleDateFormat("HH:mm", Locale.ROOT);
    private final Runnable tick = this::tick;

    /** @param backText spoken text of the arrow */
    public PageHead(Context c, Palette p, CharSequence name, CharSequence backText, Runnable onBack) {
        super(c);
        back = Ui.iconButton(c, p, com.hadesvault.nexusdrive.R.drawable.home_back, backText, onBack);
        back.setBackground(Ui.touchArea(c, p.soft, p.text, Ui.KEY_RADIUS));
        addView(back);
        title = Ui.figure(c, p.text, 28);
        title.setText(name);
        title.setEllipsize(TextUtils.TruncateAt.END);
        if (Build.VERSION.SDK_INT >= 28) title.setAccessibilityHeading(true);
        addView(title);
        clock = Ui.figure(c, p.text, 30);
        addView(clock);
        clock.setText(format.format(new Date()));
    }

    public void title(CharSequence name) {
        title.setText(name);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        tick();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    /** Once a minute. A page is left after a short time, so it need not stop while the page is hidden. */
    private void tick() {
        removeCallbacks(tick);
        long now = System.currentTimeMillis();
        clock.setText(format.format(new Date(now)));
        postDelayed(tick, MINUTE_MS - Math.floorMod(now, MINUTE_MS) + 20);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, Ui.dp(getContext(), HEIGHT));
        int touch = MeasureSpec.makeMeasureSpec(Ui.dp(getContext(), Ui.TOUCH), MeasureSpec.EXACTLY);
        back.measure(touch, touch);
        int free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        clock.measure(free, free);
        int room = w - Ui.dp(getContext(), 94 + 14 + 16) - clock.getMeasuredWidth();
        title.measure(MeasureSpec.makeMeasureSpec(Math.max(0, room), MeasureSpec.AT_MOST), free);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        Context c = getContext();
        int left = Ui.dp(c, Ui.GAP);
        int top = Ui.dp(c, 6);
        back.layout(left, top, left + back.getMeasuredWidth(), top + back.getMeasuredHeight());
        stand(title, Ui.dp(c, 94));
        stand(clock, r - l - Ui.dp(c, 14) - clock.getMeasuredWidth());
    }

    /** Both words stand on one line, whatever their size is. */
    private void stand(View v, int x) {
        int y = Ui.dp(getContext(), BASE) - v.getBaseline();
        v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
    }
}
