/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;

/** About the look of Android's own switch. */
public class Switch extends CompoundButton {
    private boolean on;
    private OnCheckedChangeListener listener;
    private ColorStateList thumb;
    private ColorStateList track;

    public Switch(Context c) {
        super(c);
    }

    @Override
    public boolean isChecked() {
        return on;
    }

    @Override
    public void setChecked(boolean v) {
        boolean changed = on != v;
        on = v;
        if (changed && listener != null) listener.onCheckedChanged(this, v);
    }

    @Override
    public void toggle() {
        setChecked(!on);
    }

    @Override
    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
        listener = l;
    }

    public void setThumbTintList(ColorStateList c) {
        thumb = c;
    }

    public void setTrackTintList(ColorStateList c) {
        track = c;
    }

    private int of(ColorStateList c, int other) {
        return c == null ? other : c.getColorForState(on ? new int[]{android.R.attr.state_checked, android.R.attr.state_enabled}
                : new int[]{android.R.attr.state_enabled}, c.getDefaultColor());
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        float d = getResources().getDisplayMetrics().density;
        super.onMeasure(ws, hs);
        setMeasuredDimension(resolveSize(getMeasuredWidth() + Math.round(47 * d), ws), resolveSize(Math.max(getMeasuredHeight(), Math.round(27 * d)), hs));
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float d = getResources().getDisplayMetrics().density;
        float right = getWidth() - getPaddingRight() - 4 * d;
        float y = getHeight() / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(of(track, 0xFF777777));
        c.drawRoundRect(right - 34 * d, y - 7 * d, right, y + 7 * d, 7 * d, 7 * d, p);
        p.setColor(of(thumb, 0xFFEEEEEE));
        c.drawCircle(on ? right - 8 * d : right - 26 * d, y, 10 * d, p);
    }
}
