/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import com.hadesvault.radar.client.RadarContract;

import java.util.function.Predicate;

/**
 * The last word of Radar, for all parts of the home screen: the line, the plate and the signs have one source. Main thread only.
 * Who fills it also ends a warning that Radar does not repeat. No warning never means that the way is clear.
 */
public final class RadarNews {
    /** Seen from the own car, on both sides of the road. UNKNOWN: Radar has named no side. */
    public enum Side { UNKNOWN, FRONT, REAR, LEFT, RIGHT }

    private final Listeners listeners = new Listeners();
    private Side side = Side.UNKNOWN;
    private int level = RadarContract.LEVEL_NONE;
    private String text = "";
    private boolean watching;
    private Views views = Views.UNKNOWN;
    private Boolean sound;
    private Predicate<Boolean> askSound;

    public Side side() {
        return side;
    }

    /** RadarContract.LEVEL_... */
    public int level() {
        return level;
    }

    /** As Radar has sent it, in its language. Empty without a warning. */
    public String text() {
        return text;
    }

    public boolean watching() {
        return watching;
    }

    /** Which sides of the car Radar looks at. All UNKNOWN when it does not run or nobody hears it. */
    public Views views() {
        return views;
    }

    public void views(Views v) {
        // Radar repeats it each second: nothing is drawn again for that.
        if (v.equals(views)) return;
        views = v;
        listeners.fire();
    }

    /** Whether Radar makes sounds; null while that is not known. */
    public Boolean sound() {
        return sound;
    }

    /** @param level RadarContract.LEVEL_...; LEVEL_NONE ends the warning, whatever the other values are */
    public void warning(Side s, int level, String text) {
        boolean none = level == RadarContract.LEVEL_NONE;
        Side newSide = none || s == null ? Side.UNKNOWN : s;
        String newText = none || text == null ? "" : text;
        // Radar repeats a warning each second: nothing is drawn again for that.
        if (newSide == side && level == this.level && newText.equals(this.text)) return;
        side = newSide;
        this.level = level;
        this.text = newText;
        listeners.fire();
    }

    /** Whether Radar runs and looks. When it does not, its last warning ends too, and what it said of the sides. */
    public void watching(boolean on) {
        boolean ends = !on && (level != RadarContract.LEVEL_NONE || !views.unknown());
        if (on == watching && !ends) return;
        watching = on;
        if (ends) {
            side = Side.UNKNOWN;
            level = RadarContract.LEVEL_NONE;
            text = "";
            views = Views.UNKNOWN;
        }
        listeners.fire();
    }

    /** What Radar itself has said about its sound; null: not known any more. */
    public void soundIs(Boolean on) {
        if (on == null ? sound == null : on.equals(sound)) return;
        sound = on;
        listeners.fire();
    }

    /** Asks Radar to change its sound. sound() changes only when Radar answers. @return false when Radar cannot be reached */
    public boolean askSound(boolean on) {
        return askSound != null && askSound.test(on);
    }

    /** Who carries askSound() to Radar, and says whether that can be done; null for nobody. */
    public void onAskSound(Predicate<Boolean> to) {
        askSound = to;
    }

    /** Calls changed after each real change, until cancelled. */
    public Cancel listen(Runnable changed) {
        return listeners.add(changed);
    }
}
