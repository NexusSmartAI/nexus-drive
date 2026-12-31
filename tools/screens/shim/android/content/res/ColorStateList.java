/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.content.res;

public class ColorStateList {
    private final int[][] states;
    private final int[] colors;

    public ColorStateList(int[][] states, int[] colors) {
        this.states = states;
        this.colors = colors;
    }

    public static ColorStateList valueOf(int c) {
        return new ColorStateList(new int[][]{{}}, new int[]{c});
    }

    public int getDefaultColor() {
        return getColorForState(new int[0], colors[0]);
    }

    public int getColorForState(int[] now, int other) {
        for (int i = 0; i < states.length; i++) {
            boolean all = true;
            for (int s : states[i]) {
                boolean has = false;
                for (int n : now) has |= n == Math.abs(s);
                all &= s > 0 == has;
            }
            if (all) return colors[i];
        }
        return other;
    }
}
