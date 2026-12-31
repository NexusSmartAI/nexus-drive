/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Ui;

/** Title and artist in two lines, and below them previous, play and next. For a card that shows something else as well. */
@SuppressLint("ViewConstructor")
final class MediaStrip extends LinearLayout {
    interface Buttons {
        void previous();

        void toggle();

        void next();
    }

    private final TextView title;
    private final TextView artist;
    private final View before;
    private final ImageView play;
    private boolean playing;

    MediaStrip(Context c, Palette p, Buttons buttons) {
        super(c);
        setOrientation(VERTICAL);
        setGravity(Gravity.BOTTOM);
        title = line(c, p.text);
        artist = line(c, p.textDim);
        LinearLayout row = new LinearLayout(c);
        before = Ui.iconButton(c, p, R.drawable.info_previous, c.getString(R.string.info_media_previous), buttons::previous);
        play = Ui.iconButton(c, p, R.drawable.info_play, c.getString(R.string.info_media_play), buttons::toggle);
        play.setImageTintList(ColorStateList.valueOf(p.accentText));
        LayoutParams each = new LayoutParams(0, Ui.dp(c, Ui.TOUCH), 1);
        row.addView(before, each);
        row.addView(play, each);
        row.addView(Ui.iconButton(c, p, R.drawable.info_next, c.getString(R.string.info_media_next), buttons::next), each);
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private TextView line(Context c, int color) {
        TextView t = Ui.text(c, color, Ui.TEXT_MIN);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        addView(t, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return t;
    }

    void set(String titleText, String artistText, boolean nowPlaying) {
        if (!TextUtils.equals(title.getText(), titleText)) title.setText(titleText);
        if (!TextUtils.equals(artist.getText(), artistText)) artist.setText(artistText);
        if (nowPlaying == playing) return;
        playing = nowPlaying;
        play.setImageResource(nowPlaying ? R.drawable.info_pause : R.drawable.info_play);
        play.setContentDescription(getContext().getString(nowPlaying ? R.string.info_media_pause : R.string.info_media_play));
    }

    /** Changes only what is different, because a change asks for another layout. */
    void fit(boolean song, boolean previous) {
        see(title, song);
        see(artist, song);
        see(before, previous);
    }

    static void see(View v, boolean on) {
        int wanted = on ? VISIBLE : GONE;
        if (v.getVisibility() != wanted) v.setVisibility(wanted);
    }
}
