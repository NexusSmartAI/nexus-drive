/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.core.Views;

import java.util.function.Consumer;

/**
 * The look of the camera card: the view from above as a drawing, one word, and a note only when there is something to say. A
 * small key at the lower edge can say that the window of the 360 app fits here.
 */
@SuppressLint("ViewConstructor")
final class CameraCard extends ArtTile {
    private final Consumer<Still> art;
    private final TextView word;
    private final TextView note;
    private final ImageView move;
    private final boolean moves;
    /** Null until the first layout. */
    private CameraFit fit;
    private Views views = Views.UNKNOWN;

    /**
     * @param art   gets the drawing for the picture behind the screen
     * @param moves show the small key, if the window of the 360 app has room here
     */
    CameraCard(Context c, Palette p, boolean moves, Consumer<Still> art, Runnable onTap) {
        super(c, p, onTap);
        this.art = art;
        this.moves = moves;
        word = words(p.text, 30, true);
        note = words(p.textDim, Ui.TEXT_MIN, false);
        move = Ui.iconButton(c, p, R.drawable.info_move, c.getString(R.string.info_camera_place),
                () -> Toast.makeText(c, R.string.info_camera_place_how, Toast.LENGTH_LONG).show());
        // Seldom needed, so it stays in the background.
        move.setImageTintList(ColorStateList.valueOf(Palette.part(p.faint, 0.6f)));
        move.setVisibility(GONE);
        addView(move);
    }

    /** Orders a new picture. @param v which sides Radar watches */
    void views(Views v) {
        if (v.equals(views)) return;
        views = v;
        if (fit != null) art.accept(CameraArt.still(fit, v));
    }

    /**
     * @param large for "360°"; smaller for a name
     * @param more  the note, or ""
     */
    void show(CharSequence name, boolean large, CharSequence more, CharSequence spoken) {
        word.setTextSize(large ? 30 : 24);
        // The sign for degrees weighs little, so its digits stand in the middle and not the whole.
        word.setTranslationX(large ? dp(3) : 0);
        set(word, name);
        if (note.getText().length() == 0 != (more.length() == 0)) requestLayout();
        set(note, more);
        setContentDescription(spoken);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        see(move, moves && MeasureSpec.getSize(widthSpec) >= View360.WINDOW_WIDTH
                && MeasureSpec.getSize(heightSpec) >= View360.WINDOW_HEIGHT);
        super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float dp = getResources().getDisplayMetrics().density;
        CameraFit now = new CameraFit((int) ((r - l) / dp), (int) ((b - t) / dp), note.getText().length() > 0);
        boolean first = fit == null;
        fit = now;
        if (changed || first) art.accept(CameraArt.still(fit, views));
        on(word, dp(fit.word), dp(8));
        on(note, dp(fit.note), dp(8));
        int size = dp(Ui.TOUCH);
        square(move, r - l - dp(6) - size, b - t - dp(6) - size, size);
    }
}
