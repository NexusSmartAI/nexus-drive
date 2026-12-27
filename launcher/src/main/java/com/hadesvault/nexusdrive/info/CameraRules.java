package com.hadesvault.nexusdrive.info;

import java.util.List;
import java.util.Locale;

/** Decisions and sums for the camera card, without Android objects. */
final class CameraRules {
    private static final int MAX_PIXELS = 1280 * 720;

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
     * Whether Android opens windows with bounds. This is what Android 9 looks at when it starts: the device feature
     * or the developer option. The option alone does not help on a player that calls itself a low memory device.
     */
    static boolean freeWindows(boolean feature, boolean developerOption, boolean lowMemoryDevice) {
        return feature || developerOption && !lowMemoryDevice;
    }

    /**
     * The window over the widget, at least min wide and high and completely on the screen.
     *
     * @return left, top, right, bottom; null when the sizes make no sense
     */
    static int[] window(int left, int top, int width, int height, int screenW, int screenH, int min) {
        if (width <= 0 || height <= 0 || screenW <= 0 || screenH <= 0) return null;
        int w = Math.min(screenW, Math.max(width, min));
        int h = Math.min(screenH, Math.max(height, min));
        int x = Math.max(0, Math.min(screenW - w, left - (w - width) / 2));
        int y = Math.max(0, Math.min(screenH - h, top - (h - height) / 2));
        return new int[]{x, y, x + w, y + h};
    }

    /** The camera window opens by itself at most once after each start of the player. */
    static boolean autoOpen(boolean wanted, long bootCount, long lastBootCount) {
        return wanted && bootCount >= 0 && bootCount != lastBootCount;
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
