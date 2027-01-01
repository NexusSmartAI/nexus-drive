/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Plain text in one style. Spans are not drawn. */
public class TextView extends View {
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private CharSequence text = "";
    private CharSequence hint;
    private int color = 0xFFFFFFFF;
    private int hintColor = 0xFF808080;
    private int gravity = Gravity.TOP | Gravity.LEFT;
    private int maxLines = Integer.MAX_VALUE;
    private int minLines;
    private int maxWidth = Integer.MAX_VALUE;
    private int minWidth;
    private int minHeight;
    private boolean pad = true;
    private float add;
    private float times = 1;
    private TextUtils.TruncateAt cut;
    private final Drawable[] around = new Drawable[4];
    private int aroundGap;
    private int autoLeast;
    private int autoMost;
    private List<String> lines = new ArrayList<>();
    private int linesFor = -1;

    public TextView(Context c) {
        super(c);
        paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14, getResources().getDisplayMetrics()));
    }

    public TextView(Context c, AttributeSet a) {
        this(c);
    }

    public TextView(Context c, AttributeSet a, int style) {
        this(c);
    }

    public TextPaint getPaint() {
        return paint;
    }

    public void setText(CharSequence s) {
        text = s == null ? "" : s;
        linesFor = -1;
        requestLayout();
    }

    public final void setText(int id) {
        setText(getContext().getText(id));
    }

    public CharSequence getText() {
        return text;
    }

    public int length() {
        return text.length();
    }

    public final void setHint(CharSequence s) {
        hint = s;
        requestLayout();
    }

    public final void setHint(int id) {
        setHint(getContext().getText(id));
    }

    public final void setHintTextColor(int c) {
        hintColor = c;
    }

    public void setTextSize(float sp) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
    }

    public void setTextSize(int unit, float v) {
        paint.setTextSize(TypedValue.applyDimension(unit, v, getResources().getDisplayMetrics()));
        linesFor = -1;
        requestLayout();
    }

    public float getTextSize() {
        return paint.getTextSize();
    }

    public void setTextColor(int c) {
        color = c;
    }

    public void setTextColor(ColorStateList c) {
        color = c.getDefaultColor();
    }

    public final int getCurrentTextColor() {
        return color;
    }

    public void setTypeface(Typeface t) {
        paint.setTypeface(t);
        linesFor = -1;
        requestLayout();
    }

    public void setTypeface(Typeface t, int style) {
        setTypeface(Typeface.create(t, style));
    }

    public Typeface getTypeface() {
        return paint.getTypeface();
    }

    public void setLetterSpacing(float s) {
        paint.setLetterSpacing(s);
        requestLayout();
    }

    public void setGravity(int g) {
        gravity = g;
    }

    public int getGravity() {
        return gravity;
    }

    public void setSingleLine() {
        setMaxLines(1);
    }

    public void setSingleLine(boolean on) {
        setMaxLines(on ? 1 : Integer.MAX_VALUE);
    }

    public void setMaxLines(int n) {
        maxLines = n;
        linesFor = -1;
        requestLayout();
    }

    public int getMaxLines() {
        return maxLines;
    }

    public void setMinLines(int n) {
        minLines = n;
        requestLayout();
    }

    public void setLines(int n) {
        minLines = maxLines = n;
        requestLayout();
    }

    public void setMaxWidth(int w) {
        maxWidth = w;
        requestLayout();
    }

    public void setMinWidth(int w) {
        minWidth = w;
        requestLayout();
    }

    public void setMinHeight(int h) {
        minHeight = h;
        requestLayout();
    }

    public void setIncludeFontPadding(boolean on) {
        pad = on;
        requestLayout();
    }

    public void setLineSpacing(float add, float times) {
        this.add = add;
        this.times = times;
        requestLayout();
    }

    public void setEllipsize(TextUtils.TruncateAt t) {
        cut = t;
    }

    public void setAutoSizeTextTypeUniformWithConfiguration(int least, int most, int step, int unit) {
        autoLeast = Math.round(TypedValue.applyDimension(unit, least, getResources().getDisplayMetrics()));
        autoMost = Math.round(TypedValue.applyDimension(unit, most, getResources().getDisplayMetrics()));
        requestLayout();
    }

    public void setCompoundDrawables(Drawable l, Drawable t, Drawable r, Drawable b) {
        around[0] = l;
        around[1] = t;
        around[2] = r;
        around[3] = b;
        requestLayout();
    }

    public void setCompoundDrawablesRelative(Drawable l, Drawable t, Drawable r, Drawable b) {
        setCompoundDrawables(l, t, r, b);
    }

    public void setCompoundDrawablesWithIntrinsicBounds(Drawable l, Drawable t, Drawable r, Drawable b) {
        for (Drawable d : new Drawable[]{l, t, r, b}) if (d != null) d.setBounds(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        setCompoundDrawables(l, t, r, b);
    }

    public void setCompoundDrawablesRelativeWithIntrinsicBounds(Drawable l, Drawable t, Drawable r, Drawable b) {
        setCompoundDrawablesWithIntrinsicBounds(l, t, r, b);
    }

    public Drawable[] getCompoundDrawables() {
        return around;
    }

    public void setCompoundDrawablePadding(int p) {
        aroundGap = p;
        requestLayout();
    }

    public void setCompoundDrawableTintList(ColorStateList c) {
        for (Drawable d : around) if (d != null) d.setTintList(c);
    }

    public int getLineCount() {
        return lines.size();
    }

    private int side(int i) {
        Drawable d = around[i];
        return d == null ? 0 : (i % 2 == 0 ? d.getBounds().width() : d.getBounds().height()) + aroundGap;
    }

    private int across() {
        return getPaddingLeft() + getPaddingRight() + side(0) + side(2);
    }

    private int down() {
        return getPaddingTop() + getPaddingBottom() + side(1) + side(3);
    }

    private String shown() {
        return (text.length() == 0 && hint != null ? hint : text).toString();
    }

    private void lines(int width) {
        if (width == linesFor) return;
        linesFor = width;
        lines = split(shown(), paint, width, maxLines, cut != null);
    }

    /** Breaks at spaces, and inside a word only when it is wider than the line. */
    public static List<String> split(String all, Paint p, float width, int most, boolean dots) {
        List<String> out = new ArrayList<>();
        for (String part : all.split("\n", -1)) {
            String line = "";
            for (String word : part.split(" ", -1)) {
                String more = line.isEmpty() ? word : line + " " + word;
                if (most == 1 || p.measureText(more) <= width + 0.5f) {
                    line = more;
                    continue;
                }
                if (!line.isEmpty()) out.add(line);
                line = word;
                while (p.measureText(line) > width + 0.5f && line.length() > 1) {
                    int n = Math.max(1, p.breakText(line, true, width, null));
                    if (n >= line.length()) break;
                    out.add(line.substring(0, n));
                    line = line.substring(n);
                }
            }
            out.add(line);
        }
        boolean more = out.size() > most;
        while (out.size() > most) out.remove(out.size() - 1);
        int last = out.size() - 1;
        if (dots && last >= 0 && (more || p.measureText(out.get(last)) > width + 0.5f)) {
            String s = out.get(last);
            while (!s.isEmpty() && p.measureText(s + "\u2026") > width) s = s.substring(0, s.length() - 1);
            out.set(last, s + "\u2026");
        }
        return out;
    }

    private float step() {
        return Math.round(paint.getFontSpacing()) * times + add;
    }

    private int high() {
        Paint.FontMetricsInt m = paint.getFontMetricsInt();
        int n = Math.max(minLines, Math.max(1, lines.size()));
        int one = m.descent - m.ascent;
        int extra = pad ? m.ascent - m.top + m.bottom - m.descent : 0;
        return Math.round((n - 1) * step()) + one + extra;
    }

    @Override
    protected void onMeasure(int ws, int hs) {
        int room = MeasureSpec.getMode(ws) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE / 4 : MeasureSpec.getSize(ws);
        room = Math.min(room, maxWidth) - across();
        if (autoMost > 0) fit(room, MeasureSpec.getMode(hs) == MeasureSpec.UNSPECIFIED ? Integer.MAX_VALUE : MeasureSpec.getSize(hs) - down());
        linesFor = -1;
        lines(Math.max(0, room));
        float w = 0;
        for (String s : lines) w = Math.max(w, paint.measureText(s));
        int wide = Math.max((int) Math.ceil(w) + across(), Math.max(minWidth, getSuggestedMinimumWidth()));
        int high = Math.max(high() + down(), Math.max(minHeight, getSuggestedMinimumHeight()));
        for (int i = 0; i < 4; i += 2) if (around[i] != null) high = Math.max(high, around[i].getBounds().height() + getPaddingTop() + getPaddingBottom());
        setMeasuredDimension(resolveSize(wide, ws), resolveSize(high, hs));
        lines(getMeasuredWidth() - across());
    }

    private void fit(int w, int h) {
        for (int s = autoMost; s >= autoLeast; s--) {
            paint.setTextSize(s);
            lines = split(shown(), paint, w, maxLines, false);
            boolean fits = high() <= h;
            for (String line : lines) fits &= paint.measureText(line) <= w;
            if (fits) return;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth() - across();
        int h = getHeight() - down();
        lines(w);
        int x0 = getPaddingLeft() + side(0);
        int y0 = getPaddingTop() + side(1);
        sideDrawings(c, w, h, x0, y0);
        boolean empty = text.length() == 0 && hint != null;
        paint.setColor(empty ? hintColor : color);
        Paint.FontMetricsInt m = paint.getFontMetricsInt();
        int g = gravity & Gravity.VERTICAL_GRAVITY_MASK;
        int high = high();
        float y = y0 + (g == Gravity.CENTER_VERTICAL ? (h - high) / 2 : g == Gravity.BOTTOM ? h - high : 0) - (pad ? m.top : m.ascent);
        for (String s : lines) {
            float wide = paint.measureText(s);
            int way = gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            float x = x0 + (way == Gravity.CENTER_HORIZONTAL ? (w - wide) / 2 : way == Gravity.RIGHT ? w - wide : 0);
            c.drawText(s, x, y, paint);
            y += step();
        }
    }

    /** Where the first line stands. */
    public int getBaseline() {
        int h = getMeasuredHeight() - down();
        lines(getMeasuredWidth() - across());
        Paint.FontMetricsInt m = paint.getFontMetricsInt();
        int g = gravity & Gravity.VERTICAL_GRAVITY_MASK;
        int high = high();
        return getPaddingTop() + side(1) + (g == Gravity.CENTER_VERTICAL ? (h - high) / 2 : g == Gravity.BOTTOM ? h - high : 0)
                - (pad ? m.top : m.ascent);
    }

    private void sideDrawings(Canvas c, int w, int h, int x0, int y0) {
        for (int i = 0; i < 4; i++) {
            Drawable d = around[i];
            if (d == null) continue;
            int dw = d.getBounds().width();
            int dh = d.getBounds().height();
            c.save();
            c.translate(i == 0 ? getPaddingLeft() : i == 2 ? getWidth() - getPaddingRight() - dw : x0 + (w - dw) / 2f,
                    i == 1 ? getPaddingTop() : i == 3 ? getHeight() - getPaddingBottom() - dh : y0 + (h - dh) / 2f);
            d.draw(c);
            c.restore();
        }
    }
}
