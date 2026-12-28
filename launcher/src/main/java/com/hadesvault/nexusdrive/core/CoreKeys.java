/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Settings that more than one package reads. Home shows them in its "General" and "Look" sections. */
public final class CoreKeys {
    public enum ThemeMode { AUTO, DAY, NIGHT }

    /** Shown in the top line of home. Empty until the user gives one. */
    public static final Key<String> CAR_NAME = Key.text("core.car_name", "", 40);
    public static final Key<Units.Speed> SPEED_UNIT = Key.choice("core.speed_unit", Units.Speed.KMH);
    public static final Key<Units.Temperature> TEMPERATURE_UNIT =
            Key.choice("core.temperature_unit", Units.Temperature.CELSIUS);
    public static final Key<ThemeMode> THEME = Key.choice("core.theme", ThemeMode.AUTO);
    public static final Key<Palette.Accent> ACCENT = Key.choice("core.accent", Palette.Accent.BLUE);

    private CoreKeys() {
    }
}
