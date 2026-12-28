/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.media.session.PlaybackState;

import java.util.List;

/** Rules for media sessions, without Android objects. */
final class MediaPick {
    private static final int MAX_TEXT = 200;

    private MediaPick() {
    }

    /** True while the user hears something or is about to. */
    static boolean playing(int state) {
        switch (state) {
            case PlaybackState.STATE_PLAYING:
            case PlaybackState.STATE_BUFFERING:
            case PlaybackState.STATE_CONNECTING:
            case PlaybackState.STATE_FAST_FORWARDING:
            case PlaybackState.STATE_REWINDING:
            case PlaybackState.STATE_SKIPPING_TO_NEXT:
            case PlaybackState.STATE_SKIPPING_TO_PREVIOUS:
            case PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM:
                return true;
            default:
                return false;
        }
    }

    /**
     * Chooses the session to show. Android lists the most important one first.
     *
     * @param before index of the session shown until now, or -1
     * @return the index, or -1 when there is none
     */
    static int choose(List<Integer> states, int before) {
        if (before >= 0 && before < states.size() && playing(states.get(before))) return before;
        for (int i = 0; i < states.size(); i++) {
            if (playing(states.get(i))) return i;
        }
        if (before >= 0 && before < states.size()) return before;
        return states.isEmpty() ? -1 : 0;
    }

    /** The first text that is not empty, as one line of limited length. */
    static String text(CharSequence... candidates) {
        for (CharSequence s : candidates) {
            if (s == null) continue;
            String cut = s.subSequence(0, Math.min(s.length(), MAX_TEXT)).toString();
            String clean = cut.replaceAll("[\\p{Cntrl}\\s]+", " ").trim();
            if (!clean.isEmpty()) return clean;
        }
        return "";
    }

    /** Size for a cover so that its longer side is at most max; never larger than the original. */
    static int[] coverSize(int width, int height, int max) {
        if (width <= 0 || height <= 0 || max <= 0) return new int[]{0, 0};
        double scale = Math.min(1, (double) max / Math.max(width, height));
        return new int[]{Math.max(1, (int) Math.round(width * scale)), Math.max(1, (int) Math.round(height * scale))};
    }
}
