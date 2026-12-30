/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.info.InfoKeys.WindowTrial;

import java.util.List;
import java.util.Locale;

/** Decisions and sums for the camera card, without Android objects. */
final class CameraRules {
    static final long AUTO_GAP_MS = 10 * 60000;
    /**
     * A window that is still over home after this time works. Android may need 10 s to tell home that it is hidden,
     * counted from the first picture of the app, and a slow player needs some seconds for that picture.
     */
    static final long PROOF_MS = 20000;
    /** Until then such a proof can still be taken back. */
    static final long LATE_MS = 60000;
    static final long REVERSING_MS = 2000;
    private static final int MAX_PIXELS = 1280 * 720;

    /**
     * Beside the 360 app of the maker the card is only the way into that app, and the place for its window, whatever was
     * chosen before: no camera is ever opened there; see View360.
     */
    static InfoKeys.CameraMode mode(InfoKeys.CameraMode chosen, boolean makerApp) {
        return makerApp ? InfoKeys.CameraMode.SHORTCUT : chosen;
    }

    private CameraRules() {
    }

    /** How well an app looks like a camera app of the car. Only a suggestion: the user confirms it. */
    static int score(String label, String packageName) {
        String name = label == null ? "" : label.toLowerCase(Locale.ROOT);
        String pack = packageName == null ? "" : packageName.toLowerCase(Locale.ROOT);
        int score = 0;
        // The last two mean "panorama" and "reversing" in Chinese.
        for (String word : new String[]{"360", "avm", "surround", "around view", "bird", "panoram",
                "\u5168\u666f", "\u5012\u8f66"}) {
            if (name.contains(word)) score += 10;
            if (pack.contains(word)) score += 6;
        }
        for (String word : new String[]{"camera", "reverse", "reversing", "backcar", "dvr", "\u6444\u50cf"}) {
            if (name.contains(word)) score += 3;
            if (pack.contains(word)) score += 2;
        }
        return score;
    }

    /**
     * Whether the camera window may open by itself: at most once for each start of home, and never often, so that an
     * app that pushes home out of the memory cannot start a loop.
     *
     * @param used       this home screen has already done it, and the player has not slept since then
     * @param boot       number of starts of the player, -1 when Android does not say; lastBoot at the last opening
     * @param now        milliseconds since the start of the player; lastAt at the last opening, -1 for never
     */
    static boolean autoOpen(boolean wanted, WindowTrial trial, boolean used, long boot, long lastBoot, long now,
                            long lastAt) {
        if (!wanted || trial == WindowTrial.FULL_SCREEN) return false;
        if (lastAt < 0 || now < lastAt || boot >= 0 && boot != lastBoot) return true;
        return !used && now - lastAt >= AUTO_GAP_MS;
    }

    /**
     * Home has disappeared by itself after the window was opened. Once may be chance, for example CarPlay that has
     * just started or the reversing picture of the player. Twice in a row means that the app covers home.
     *
     * @param now   what is saved at this moment
     * @param since milliseconds since the opening
     */
    static WindowTrial homeWent(WindowTrial now, long since) {
        if (since < 0 || since >= LATE_MS || now == WindowTrial.FULL_SCREEN) return now;
        if (since >= PROOF_MS) return now == WindowTrial.WORKS ? WindowTrial.DOUBT : now;
        return now == WindowTrial.DOUBT ? WindowTrial.FULL_SCREEN : WindowTrial.DOUBT;
    }

    /**
     * The pause before the direct preview tries again by itself. It never gives up, because a camera may start late,
     * but the pauses grow. Each try opens only a camera that Android calls free.
     *
     * @param code  why it stopped; see CameraPreview, and "frozen"
     * @param tries how often in a row this has happened, from 1
     * @return -1 when only a tap may start it again
     */
    static long retryPause(String code, int tries) {
        long[] pauses;
        switch (code) {
            case "busy":
                return Math.min(60000, 5000L << Math.min(tries - 1, 4));
            case "taken":
                pauses = new long[]{5000, 15000, 30000, 60000};
                break;
            case "no_camera":
                pauses = new long[]{10000, 30000, 60000, 60000, 60000, 5 * 60000, 15 * 60000};
                break;
            case "reversing":
                // Only looks again. The camera stays closed until the car goes forward.
                return REVERSING_MS;
            case "refused":
                return -1;
            default:
                pauses = new long[]{10000, 30000, 60000, 5 * 60000, 15 * 60000};
                break;
        }
        return pauses[Math.min(tries, pauses.length) - 1];
    }

    /**
     * Chooses a preview size: the smallest that covers the view, but never more than 1280x720 pixels, because every
     * pixel costs the weak player time.
     *
     * @param sizes width and height pairs
     * @return index, or -1 for an empty list
     */
    static int previewSize(List<int[]> sizes, int viewW, int viewH) {
        int longer = Math.max(viewW, viewH);
        int shorter = Math.min(viewW, viewH);
        int best = -1;
        for (int i = 0; i < sizes.size(); i++) {
            if (sizes.get(i)[0] <= 0 || sizes.get(i)[1] <= 0) continue;
            if (best < 0 || better(sizes.get(i), sizes.get(best), longer, shorter)) best = i;
        }
        return best;
    }

    private static boolean better(int[] a, int[] b, int longer, int shorter) {
        long pa = (long) a[0] * a[1];
        long pb = (long) b[0] * b[1];
        boolean fitsA = pa <= MAX_PIXELS;
        boolean fitsB = pb <= MAX_PIXELS;
        if (fitsA != fitsB) return fitsA;
        if (!fitsA) return pa < pb;
        boolean coversA = covers(a, longer, shorter);
        boolean coversB = covers(b, longer, shorter);
        if (coversA != coversB) return coversA;
        return coversA ? pa < pb : pa > pb;
    }

    private static boolean covers(int[] s, int longer, int shorter) {
        return Math.max(s[0], s[1]) >= longer && Math.min(s[0], s[1]) >= shorter;
    }

    /**
     * How to undo the stretching of a TextureView so that the whole camera picture is visible and upright.
     *
     * @param sensorDegrees  CameraCharacteristics.SENSOR_ORIENTATION
     * @param displayDegrees rotation of the display: 0, 90, 180, 270
     * @return scale x, scale y, rotation in degrees; scale first, then rotate, both around the centre of the view
     */
    static float[] fit(int bufferW, int bufferH, int sensorDegrees, int displayDegrees, int viewW, int viewH) {
        if (bufferW <= 0 || bufferH <= 0 || viewW <= 0 || viewH <= 0) return new float[]{1, 1, 0};
        boolean sideways = sensorDegrees % 180 != 0;
        float w = sideways ? bufferH : bufferW;
        float h = sideways ? bufferW : bufferH;
        int turn = Math.floorMod(-displayDegrees, 360);
        boolean turned = turn % 180 != 0;
        float scale = Math.min(viewW / (turned ? h : w), viewH / (turned ? w : h));
        return new float[]{w * scale / viewW, h * scale / viewH, turn};
    }
}
