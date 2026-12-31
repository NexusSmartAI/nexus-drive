/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.graphics.drawable.Drawable;

import java.util.Collections;
import java.util.List;

/**
 * One tile on the first page of the settings. It only describes; home draws it. Either it shows all its answers, and one tap
 * changes, or the whole tile is one key.
 */
public final class SettingsTile {
    /** One of the answers that stand side by side. The tap saves at once; then the section calls RowHost.refresh(). */
    public static final class Answer {
        public final CharSequence label;
        /** Null: only the word. */
        public final Drawable picture;
        public final boolean chosen;
        public final Runnable tap;

        public Answer(CharSequence label, Drawable picture, boolean chosen, Runnable tap) {
            this.label = label;
            this.picture = picture;
            this.chosen = chosen;
            this.tap = tap;
        }
    }

    /** Short and fixed, for example "sound". Home puts the tiles in order by it. */
    public final String id;
    public final int titleRes;
    /** Empty when the whole tile is one key. */
    public final List<Answer> answers;
    /** Only without answers; may be null. */
    public final Drawable picture;
    /** A short line below the title, or null. */
    public final CharSequence note;
    /** Only without answers; null: the tile only shows something. */
    public final Runnable tap;
    /** Width in columns of the page, 1 or 2. */
    public final int columns;

    private SettingsTile(String id, int titleRes, List<Answer> answers, Drawable picture, CharSequence note, Runnable tap,
            int columns) {
        if (columns < 1 || columns > 2) throw new IllegalArgumentException("columns");
        this.id = id;
        this.titleRes = titleRes;
        this.answers = answers;
        this.picture = picture;
        this.note = note;
        this.tap = tap;
        this.columns = columns;
    }

    /** All answers are in sight. */
    public static SettingsTile choice(String id, int titleRes, List<Answer> answers, int columns) {
        if (answers.isEmpty()) throw new IllegalArgumentException("no answers");
        return new SettingsTile(id, titleRes, Collections.unmodifiableList(answers), null, null, null, columns);
    }

    /** The whole tile is one key. */
    public static SettingsTile key(String id, int titleRes, Drawable picture, CharSequence note, Runnable tap, int columns) {
        return new SettingsTile(id, titleRes, Collections.emptyList(), picture, note, tap, columns);
    }
}
