/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.SettingsTile;
import com.hadesvault.nexusdrive.core.TileArt;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.ArrayList;
import java.util.List;

/**
 * The words of one tile on the first page of the settings, and what can be touched there. The tile itself, its field and its
 * drawing are in the picture behind it, see FirstStill; both count from the same edges.
 */
@SuppressLint("ViewConstructor")
final class TileView extends ViewGroup {
    enum Kind { TILE, THEME, LINE, MAIN }

    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private final Palette palette;
    private final Kind kind;
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint notePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final List<Answer> answers = new ArrayList<>();
    private final Drawable arrow;
    private String title = "";
    private String note = "";
    private String titleSeen = "";
    private String noteSeen = "";
    /** A drawing that is not in the picture behind, or null. */
    private Drawable picture;
    private int columns = 1;
    private boolean choice;
    /** The line stands higher, because a tile of this row has a note. */
    private boolean high;

    /** @param arrowRes 0 for none */
    TileView(Context c, Palette p, Kind kind, int arrowRes) {
        super(c);
        palette = p;
        this.kind = kind;
        paint(titlePaint, kind == Kind.MAIN ? p.onAccent : p.text, 22, true);
        paint(notePaint, p.textDim, kind == Kind.LINE ? 19 : Ui.TEXT_MIN, false);
        arrow = arrowRes == 0 ? null : c.getDrawable(arrowRes).mutate();
        if (arrow != null) arrow.setTint(kind == Kind.MAIN ? p.onAccent : p.faint);
        setWillNotDraw(false);
    }

    private void paint(TextPaint t, int color, float size, boolean strong) {
        t.setColor(color);
        t.setTextSize(Ui.sp(getContext(), size));
        if (strong) t.setTypeface(MEDIUM);
    }

    /** Shows this tile. When it has the same shape as before, only the words and the choice change. */
    void show(SettingsTile t) {
        words(getContext().getString(t.titleRes), t.note);
        columns = t.columns;
        choice = !t.answers.isEmpty();
        picture = t.picture instanceof TileArt ? null : t.picture;
        if (choice) {
            answers(t.answers);
            setBackground(null);
        } else {
            tap(t.tap);
        }
        place();
        invalidate();
    }

    void high(boolean on) {
        if (high == on) return;
        high = on;
        place();
        invalidate();
    }

    void words(CharSequence newTitle, CharSequence newNote) {
        title = newTitle.toString();
        note = newNote == null ? "" : newNote.toString();
        // The title of answers is read before the first of them.
        setContentDescription(note.isEmpty() ? title : getContext().getString(R.string.home_tile_spoken, title, note));
        cut();
        invalidate();
    }

    void tap(Runnable r) {
        if (r != null && getBackground() == null) setBackground(Ui.touchArea(getContext(), 0, palette.text));
        if (r == null) setBackground(null);
        setFocusable(r != null);
        setOnClickListener(r == null ? null : v -> r.run());
        setClickable(r != null);
    }

    private void answers(List<SettingsTile.Answer> now) {
        if (answers.size() != now.size()) {
            answers.clear();
            removeAllViews();
            for (int i = 0; i < now.size(); i++) {
                Answer a = new Answer(getContext(), palette, kind == Kind.THEME);
                answers.add(a);
                addView(a);
            }
        }
        for (int i = 0; i < now.size(); i++) answers.get(i).show(title, now.get(i));
    }

    private int px(float dp) {
        return Ui.dp(getContext(), dp);
    }

    /** Long words end with dots, and are cut only when something has changed, not while drawing. */
    private void cut() {
        float room = getWidth() - px(22) - px(arrow == null ? 22 : 46);
        if (getWidth() == 0) return;
        // A narrow tile first gets smaller letters.
        titlePaint.setTextSize(Ui.sp(getContext(), 22));
        float wide = titlePaint.measureText(title);
        if (wide > room) titlePaint.setTextSize(Ui.sp(getContext(), Math.max(Ui.TEXT_MIN, 22 * room / wide - 0.2f)));
        titleSeen = TextUtils.ellipsize(title, titlePaint, room, TextUtils.TruncateAt.END).toString();
        float left = kind == Kind.LINE ? room - titlePaint.measureText(titleSeen) - px(19) : room;
        noteSeen = left < px(60) ? "" : TextUtils.ellipsize(note, notePaint, left, TextUtils.TruncateAt.END).toString();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(w, h);
        if (answers.isEmpty()) return;
        int high = h - px(78);
        if (kind != Kind.THEME) high += px(Answer.SHADOW);
        for (int i = 0; i < answers.size(); i++) {
            answers.get(i).measure(MeasureSpec.makeMeasureSpec(left(i + 1, w) - left(i, w) - between(), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(high, MeasureSpec.EXACTLY));
        }
    }

    /** The small screens of the themes stand close; other answers have a gap. */
    private int between() {
        return kind == Kind.THEME ? 0 : px(FirstStill.IN);
    }

    private int left(int i, int w) {
        int from = px(12 + FirstStill.IN);
        return from + Math.round((w - 2 * from + between()) * i / (float) answers.size());
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int top = px(FirstStill.WELL + FirstStill.IN);
        for (int i = 0; i < answers.size(); i++) {
            Answer a = answers.get(i);
            int x = left(i, r - l);
            a.layout(x, top, x + a.getMeasuredWidth(), top + a.getMeasuredHeight());
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        cut();
        place();
    }

    private void place() {
        int w = getWidth();
        int h = getHeight();
        if (w == 0) return;
        if (arrow != null) {
            int half = px(12.6f);
            float up = kind == Kind.TILE ? h - px(high ? 36 : 31) : h / 2f;
            int x = w - px(32);
            arrow.setBounds(x - half, Math.round(up) - half, x + half, Math.round(up) + half);
        }
        if (picture == null) return;
        float room = h - px(high ? FirstStill.LINE_WITH_NOTE : FirstStill.LINE);
        float dp = getResources().getDisplayMetrics().density;
        float k = FirstStill.scale(w / dp, room / dp, columns);
        int halfW = Math.round(picture.getIntrinsicWidth() * k / 2);
        int halfH = Math.round(picture.getIntrinsicHeight() * k / 2);
        picture.setBounds(w / 2 - halfW, Math.round(room / 2) - halfH, w / 2 + halfW, Math.round(room / 2) + halfH);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int x = px(22);
        int h = getHeight();
        if (kind == Kind.LINE || kind == Kind.MAIN) {
            float base = h / 2f + px(8.5f);
            canvas.drawText(titleSeen, x, base, titlePaint);
            if (!noteSeen.isEmpty()) canvas.drawText(noteSeen, x + titlePaint.measureText(titleSeen) + px(19), base, notePaint);
        } else if (choice) {
            canvas.drawText(titleSeen, x, px(39), titlePaint);
        } else {
            canvas.drawText(titleSeen, x, h - px(!noteSeen.isEmpty() ? 41 : high ? 28 : 23), titlePaint);
            if (!noteSeen.isEmpty()) canvas.drawText(noteSeen, x, h - px(17), notePaint);
            if (picture != null) picture.draw(canvas);
        }
        if (arrow != null) arrow.draw(canvas);
    }

    /** One answer: its drawing and its word. For the themes both the drawing and the raised key are in the picture behind. */
    private static final class Answer extends View {
        /** Below the raised key, over the edge of the field, in dp. */
        static final int SHADOW = 2;
        private final Palette palette;
        private final boolean theme;
        private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private Drawable picture;
        private String label = "";
        private String seen = "";
        private boolean chosen;

        Answer(Context c, Palette p, boolean theme) {
            super(c);
            palette = p;
            this.theme = theme;
            paint.setTypeface(MEDIUM);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(Ui.sp(c, theme ? 17 : 20));
            setFocusable(true);
            setBackground(Ui.answerArea(c, p, false));
        }

        void show(String title, SettingsTile.Answer a) {
            if (chosen != a.chosen && !theme) setBackground(Ui.answerArea(getContext(), palette, a.chosen));
            chosen = a.chosen;
            label = a.label.toString();
            picture = a.picture;
            paint.setColor(chosen ? palette.text : palette.textDim);
            setContentDescription(getContext().getString(R.string.home_tile_spoken, title, label));
            setSelected(chosen);
            setOnClickListener(v -> a.tap.run());
            place();
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            place();
        }

        private void place() {
            int w = getWidth();
            int h = getHeight();
            if (w == 0) return;
            seen = TextUtils.ellipsize(label, paint, w - Ui.dp(getContext(), 4), TextUtils.TruncateAt.END).toString();
            if (picture == null) return;
            int up = Ui.dp(getContext(), 20);
            int room = 2 * (h / 2 - up);
            float k = Math.min(1, Math.min(w / (float) picture.getIntrinsicWidth(), room / (float) picture.getIntrinsicHeight()));
            int halfW = Math.round(picture.getIntrinsicWidth() * k / 2);
            int halfH = Math.round(picture.getIntrinsicHeight() * k / 2);
            picture.setBounds(w / 2 - halfW, h / 2 - up - halfH, w / 2 + halfW, h / 2 - up + halfH);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (picture != null) picture.draw(canvas);
            float base = theme ? getHeight() - Ui.dp(getContext(), 21)
                    : picture == null ? getHeight() / 2f + Ui.dp(getContext(), 6) : getHeight() - Ui.dp(getContext(), 24 + SHADOW);
            canvas.drawText(seen, getWidth() / 2f, base, paint);
        }
    }
}
