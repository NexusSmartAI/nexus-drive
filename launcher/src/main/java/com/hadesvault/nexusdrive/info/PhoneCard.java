/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.function.Consumer;

/** The look of the phone card: the drawing with two words, or with title, artist and buttons while there is music. */
@SuppressLint("ViewConstructor")
final class PhoneCard extends ArtTile {
    interface Buttons {
        void previous();

        void toggle();

        void next();
    }

    private static final int GAP = 8;

    private final Consumer<Still> art;
    private final TextView first;
    private final TextView second;
    private final View before;
    private final ImageView play;
    private final View next;
    private boolean music;
    private boolean playing;
    private PhoneFit fit;
    /** Whether the drawing leaves room for the buttons; null before the first one. */
    private Boolean drawn;

    /** @param art gets the drawing for the picture behind the screen */
    PhoneCard(Context c, Palette p, Consumer<Still> art, Runnable onTap, Buttons buttons) {
        super(c, p, onTap);
        this.art = art;
        first = words(p.text, 21, true);
        second = words(p.text, 21, true);
        before = key(R.drawable.info_previous, R.string.info_media_previous, buttons::previous);
        play = key(R.drawable.info_play, R.string.info_media_play, buttons::toggle);
        play.setImageTintList(ColorStateList.valueOf(p.accentText));
        next = key(R.drawable.info_next, R.string.info_media_next, buttons::next);
    }

    private ImageView key(int icon, int label, Runnable onTap) {
        Context c = getContext();
        ImageView v = Ui.iconButton(c, palette, icon, c.getString(label), onTap);
        v.setBackground(Ui.key(c, palette, palette.mapKey0, palette.mapKey1, Ui.KEY_RADIUS));
        v.setVisibility(GONE);
        addView(v);
        return v;
    }

    /** @param two  "" for one line in the middle */
    void words(CharSequence one, CharSequence two, CharSequence spoken) {
        show(one, two, spoken, false);
    }

    void music(CharSequence title, CharSequence artist, CharSequence spoken, boolean nowPlaying) {
        show(title, artist, spoken, true);
        if (nowPlaying == playing) return;
        playing = nowPlaying;
        play.setImageResource(playing ? R.drawable.info_pause : R.drawable.info_play);
        play.setContentDescription(getContext().getString(playing ? R.string.info_media_pause : R.string.info_media_play));
    }

    private void show(CharSequence one, CharSequence two, CharSequence spoken, boolean withMusic) {
        boolean moves = withMusic != music || second.getText().length() == 0 != (two.length() == 0);
        music = withMusic;
        second.setTextColor(music ? palette.textDim : palette.text);
        set(first, one);
        set(second, two);
        setContentDescription(spoken);
        if (moves) requestLayout();
    }

    /** What can be seen is settled here, because a change asks for another layout. */
    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float dp = getResources().getDisplayMetrics().density;
        fit = new PhoneFit((int) (MeasureSpec.getSize(widthSpec) / dp), (int) (MeasureSpec.getSize(heightSpec) / dp), music);
        see(before, fit.keys > 0 && fit.previous);
        see(play, fit.keys > 0);
        see(next, fit.keys > 0);
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        boolean keys = fit.keys > 0;
        if (changed || drawn == null || drawn != keys) {
            drawn = keys;
            art.accept(PhoneArt.still(fit));
        }
        int size = dp(PhoneFit.KEY);
        int gap = dp(GAP);
        int count = fit.previous ? 3 : 2;
        int x = (r - l - count * size - (count - 1) * gap) / 2;
        for (View v : new View[]{before, play, next}) {
            if (v.getVisibility() == GONE) continue;
            square(v, x, dp(fit.keys), size);
            x += size + gap;
        }
        boolean one = second.getText().length() == 0;
        on(first, dp(one ? (fit.first + fit.second) / 2f : fit.first), dp(GAP));
        on(second, dp(fit.second), dp(GAP));
    }
}
