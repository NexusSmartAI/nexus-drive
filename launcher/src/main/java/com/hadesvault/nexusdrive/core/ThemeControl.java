/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Holds the current colours: dark, or light when the user has chosen that, always or with the headlamps. Main thread only. */
public final class ThemeControl {
    /** Who knows about the headlamps. It works only between the two calls. */
    interface Lamps {
        /** @param changed runs when now() has a new answer */
        void follow(Runnable changed);

        void leave();

        LampWatch.State now();
    }

    private final Settings settings;
    private final Lamps lamps;
    private final Listeners listeners = new Listeners();
    private Palette palette;
    private Palette.Accent accent;

    ThemeControl(Settings settings, Lamps lamps) {
        this.settings = settings;
        this.lamps = lamps;
        settings.listen(CoreKeys.THEME, this::refresh);
        settings.listen(CoreKeys.ACCENT, this::refresh);
        refresh();
    }

    public Palette palette() {
        return palette;
    }

    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    /** With LAMPS chosen: the player has shown that it tells when the headlamps are on. Until then the colours stay dark. */
    public boolean lampsKnown() {
        return lamps.now() != LampWatch.State.UNKNOWN;
    }

    private void refresh() {
        CoreKeys.ThemeMode mode = settings.get(CoreKeys.THEME);
        if (mode == CoreKeys.ThemeMode.LAMPS) lamps.follow(this::refresh);
        else lamps.leave();
        boolean night = mode == CoreKeys.ThemeMode.LAMPS ? lamps.now() != LampWatch.State.OFF : mode == CoreKeys.ThemeMode.NIGHT;
        Palette.Accent wanted = settings.get(CoreKeys.ACCENT);
        if (palette != null && palette.night == night && accent == wanted) return;
        accent = wanted;
        palette = Palette.of(night, wanted);
        listeners.fire();
    }
}
