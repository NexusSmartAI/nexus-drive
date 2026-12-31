/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Holds the colours of the theme that the user has chosen. Nothing else ever changes them. Main thread only. */
public final class ThemeControl {
    private final Settings settings;
    private final Listeners listeners = new Listeners();
    private Palette palette;

    ThemeControl(Settings settings) {
        this.settings = settings;
        settings.listen(CoreKeys.THEME, this::refresh);
        refresh();
    }

    public Palette palette() {
        return palette;
    }

    /** The tap on a theme. It is saved, and every open screen changes at once. */
    public void choose(Theme theme) {
        settings.set(CoreKeys.THEME, theme);
    }

    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }

    private void refresh() {
        Palette now = Palette.of(settings.get(CoreKeys.THEME));
        if (palette == now) return;
        palette = now;
        listeners.fire();
    }
}
