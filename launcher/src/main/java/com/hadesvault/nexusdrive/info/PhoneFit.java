/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/** What fits into the card of the phone app, in dp. Free of Android types. */
final class PhoneFit {
    static final int GAP = 12;
    /** The buttons for the music, with the space above them. */
    static final int BUTTONS = 72;
    /** Title and artist above the buttons. */
    static final int SONG = 50;
    /** The name of the card in two lines and the name of the app. */
    private static final int NAMES = 72;
    private static final int HINT = 26;
    private static final int LEAST_ICON = 44;
    private static final int MOST_ICON = 104;
    private static final int THREE_BUTTONS = 3 * 64;

    /** Icon above the names; else beside them. */
    final boolean tall;
    final int icon;
    /** "Tap to open". */
    final boolean hint;
    final boolean buttons;
    final boolean song;
    /** Else only play and next. */
    final boolean previous;

    /** @param music the app plays something, or has something to play */
    PhoneFit(int width, int height, boolean music) {
        int room = height - 2 * GAP;
        int names = NAMES + GAP + LEAST_ICON;
        buttons = music && room >= names + BUTTONS;
        song = buttons && room >= names + HINT + BUTTONS + SONG;
        int rest = room - (buttons ? BUTTONS : 0) - (song ? SONG : 0);
        tall = rest >= names;
        hint = rest >= (tall ? names : NAMES) + HINT;
        icon = tall ? Math.min(Math.min(MOST_ICON, width - 2 * GAP), rest - NAMES - GAP - (hint ? HINT : 0))
                : LEAST_ICON;
        previous = width - 2 * GAP >= THREE_BUTTONS;
    }
}
