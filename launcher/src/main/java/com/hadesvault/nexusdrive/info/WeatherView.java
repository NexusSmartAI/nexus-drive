/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/**
 * Draws the weather: now, details if there is room at the side, the next hours if there is room below, and always the
 * credit with the age. A tap on the credit has its own meaning. All texts and places are worked out before drawing.
 */
final class WeatherView extends View {
    /** One column of the next hours. */
    static final class Hour {
        final String time;
        final int icon;
        final String temperature;
        /** Chance of rain, or "". */
        final String rain;

        Hour(String time, int icon, String temperature, String rain) {
            this.time = time;
            this.icon = icon;
            this.temperature = temperature;
            this.rain = rain;
        }
    }

    private static final int MAX_HOURS = 8;
    /** In a lower card the present weather needs the room more; there name and age share one line. */
    private static final int CREDIT_LINE_FROM_DP = 120;

    private final Palette palette;
    private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint small = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    /** As small, but a little narrower when the words need it. */
    private final TextPaint skyText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint footerText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint centred = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final float pad;
    private final float line;

    private int icon;
    private String temperature = "";
    private String sky = "";
    private String[] details = {};
    private String credit = "";
    private String age = "";
    private String footerLong = "";
    private String footerShort = "";
    private Hour[] hours = {};
    /** Values of an earlier day are grey, so that nobody takes them for the weather of now. */
    private boolean old;

    // Results of arrange().
    private Drawable nowIcon;
    private final Drawable[] hourIcons = new Drawable[MAX_HOURS];
    private int shownHours;
    private int shownDetails;
    private String shownSky = "";
    private String shownFooter = "";
    private String[] shownDetail = {};
    private float textX;
    private float temperatureY;
    private float skyY;
    private float detailX;
    private float detailY;
    private float footerY;
    private float hoursTop;
    private float hourStep;
    private float hourIconSize;
    private boolean showRain;
    /** Drawn above shownFooter when the credit needs a line of its own, else "". */
    private String shownCredit = "";

    private Runnable creditTap;
    private boolean onCredit;

    WeatherView(Context c, Palette p) {
        super(c);
        palette = p;
        pad = Ui.dp(c, Ui.GAP);
        big.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        big.setColor(p.text);
        small.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        small.setColor(p.textDim);
        skyText.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        skyText.setColor(p.textDim);
        footerText.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        footerText.setColor(p.textDim);
        centred.setTextSize(Ui.sp(c, Ui.TEXT_MIN));
        centred.setTextAlign(Paint.Align.CENTER);
        line = small.getFontSpacing();
    }

    /** What a tap on the lowest part of the card does. */
    void onCredit(Runnable tap) {
        creditTap = tap;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        // The click comes after the finger has left, so its place is kept until then.
        float x = e.getX();
        float y = e.getY();
        onCredit = e.getActionMasked() == MotionEvent.ACTION_UP && x >= 0 && x < getWidth() && y < getHeight()
                && y >= getHeight() - Math.min(Ui.dp(getContext(), Ui.TOUCH), getHeight() / 2f);
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        boolean credited = onCredit && creditTap != null;
        onCredit = false;
        if (!credited) return super.performClick();
        playSoundEffect(SoundEffectConstants.CLICK);
        creditTap.run();
        return true;
    }

    void set(int icon, String temperature, String sky, String[] details, Hour[] hours, String credit, String age,
             String footerLong, String footerShort, boolean old) {
        this.old = old;
        big.setColor(old ? palette.textDim : palette.text);
        this.icon = icon;
        this.temperature = temperature;
        this.sky = sky;
        this.details = details;
        this.hours = hours;
        this.credit = credit;
        this.age = age;
        this.footerLong = footerLong;
        this.footerShort = footerShort;
        setContentDescription(temperature + " " + sky + ". " + footerLong);
        arrange();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        arrange();
    }

    private void arrange() {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0 || icon == 0) return;
        Context c = getContext();
        float inner = w - 2 * pad;

        footerY = h - pad * 0.7f - small.descent();
        float bottom = h - pad * 0.7f - line;
        shownCredit = "";
        footerText.setTextScaleX(1);
        if (small.measureText(footerLong) <= inner) {
            shownFooter = footerLong;
        } else if (small.measureText(credit) <= inner && bottom - line - pad >= Ui.dp(c, CREDIT_LINE_FROM_DP)) {
            shownCredit = credit;
            shownFooter = age;
            bottom -= line;
        } else {
            // The age stands at the end, so narrower letters come before cutting.
            float wide = small.measureText(footerShort);
            if (wide > inner) footerText.setTextScaleX(Math.max(0.75f, inner / wide));
            shownFooter = TextUtils.ellipsize(footerShort, footerText, inner, TextUtils.TruncateAt.END).toString();
        }

        // The hours get their place only when the present weather keeps at least 84 dp.
        hourIconSize = Ui.dp(c, 32);
        float hoursHeight = 2 * line + hourIconSize + pad * 0.5f;
        float room = bottom - pad * 0.5f;
        shownHours = 0;
        showRain = false;
        if (room - hoursHeight >= Ui.dp(c, 84) && hours.length > 0) {
            shownHours = Math.min(Math.min(hours.length, MAX_HOURS), Math.max(2, (int) (inner / Ui.dp(c, 78))));
            hourStep = inner / shownHours;
            if (room - hoursHeight - line >= Ui.dp(c, 84)) {
                showRain = true;
                hoursHeight += line;
            }
            hoursTop = bottom - hoursHeight;
            for (int i = 0; i < shownHours; i++) {
                float x = pad + hourStep * (i + 0.5f);
                hourIcons[i] = icon(hours[i].icon, palette.textDim, x - hourIconSize / 2, hoursTop + line,
                        hourIconSize);
            }
            room = hoursTop - pad * 0.5f;
        }

        float top = pad * 0.5f;
        float head = Math.max(line, Math.min(room - top, Ui.dp(c, 220)));
        top += Math.max(0, (room - top - head) / 2);
        float figure = Math.max(Ui.sp(c, 28), Math.min((head - line) / 1.0f, inner * 0.24f));
        big.setTextSize(figure);
        float block = figure * 0.78f + line;
        float iconSize = Math.min(Math.min(head, block * 1.1f), inner * 0.3f);
        // In a narrow card the words come before the size of the picture.
        skyText.setTextScaleX(1);
        float words = Math.max(big.measureText(temperature), skyText.measureText(sky));
        float lacking = words - (inner - iconSize - pad);
        if (lacking > 0) iconSize = Math.max(Math.min(iconSize, Ui.dp(c, 30)), iconSize - lacking);
        float skyRoom = inner - iconSize - pad;
        if (words > skyRoom) skyText.setTextScaleX(Math.max(0.8f, skyRoom / words));
        nowIcon = icon(icon, old ? palette.textDim : palette.accentText, pad, top + (head - iconSize) / 2, iconSize);
        textX = pad + iconSize + pad;
        temperatureY = top + (head - block) / 2 + figure * 0.74f;
        skyY = temperatureY + line;

        float textRight = w - pad;
        float left = Math.max(big.measureText(temperature), small.measureText(sky));
        detailX = textX + left + 2 * pad;
        float detailRoom = textRight - detailX;
        shownDetails = 0;
        shownDetail = new String[details.length];
        if (detailRoom >= Ui.dp(c, 110)) {
            shownDetails = Math.min(details.length, (int) (head / line));
            for (int i = 0; i < shownDetails; i++) shownDetail[i] = cut(details[i], detailRoom);
            detailY = top + (head - shownDetails * line) / 2 - small.ascent();
        }
        shownSky = TextUtils.ellipsize(sky, skyText, textRight - textX, TextUtils.TruncateAt.END).toString();
    }

    private String cut(String s, float width) {
        return TextUtils.ellipsize(s, small, width, TextUtils.TruncateAt.END).toString();
    }

    private Drawable icon(int res, int color, float x, float y, float size) {
        Drawable d = getContext().getDrawable(res);
        if (d == null) return null;
        d = d.mutate();
        d.setTint(color);
        d.setBounds(Math.round(x), Math.round(y), Math.round(x + size), Math.round(y + size));
        return d;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (nowIcon != null) nowIcon.draw(canvas);
        canvas.drawText(temperature, textX, temperatureY, big);
        canvas.drawText(shownSky, textX, skyY, skyText);
        for (int i = 0; i < shownDetails; i++) canvas.drawText(shownDetail[i], detailX, detailY + i * line, small);
        for (int i = 0; i < shownHours; i++) {
            float x = pad + hourStep * (i + 0.5f);
            centred.setColor(palette.textDim);
            canvas.drawText(hours[i].time, x, hoursTop - centred.ascent(), centred);
            if (hourIcons[i] != null) hourIcons[i].draw(canvas);
            centred.setColor(palette.text);
            float y = hoursTop + line + hourIconSize - centred.ascent();
            canvas.drawText(hours[i].temperature, x, y, centred);
            if (showRain) {
                centred.setColor(palette.textDim);
                canvas.drawText(hours[i].rain, x, y + line, centred);
            }
        }
        if (!shownCredit.isEmpty()) canvas.drawText(shownCredit, pad, footerY - line, small);
        canvas.drawText(shownFooter, pad, footerY, footerText);
    }
}
