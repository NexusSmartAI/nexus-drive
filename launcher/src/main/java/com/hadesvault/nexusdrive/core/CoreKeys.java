/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.Arrays;
import java.util.List;

/** Settings that more than one package reads. Home shows them in its "General" and "Look" sections. */
public final class CoreKeys {
    /**
     * NIGHT is dark and the normal look. DAY is light. LAMPS is light, and dark while the headlamps are on or nobody knows
     * whether they are. Only the user chooses it. Earlier versions also stored "auto".
     */
    public enum ThemeMode { NIGHT, DAY, LAMPS }

    public static final Key<Units.Speed> SPEED_UNIT = Key.choice("core.speed_unit", Units.Speed.KMH);
    public static final Key<Units.Temperature> TEMPERATURE_UNIT =
            Key.choice("core.temperature_unit", Units.Temperature.CELSIUS);
    public static final Key<ThemeMode> THEME = Key.choice("core.theme", ThemeMode.NIGHT);
    // "core.accent" of earlier versions is not read any more. It may still be stored: never use the name for something else.

    /** What {@link Headlamps} has learned about each of its signals. */
    static final List<Key<String>> LAMPS = Arrays.asList(Key.text("core.lamp_a", "", 20), Key.text("core.lamp_b", "", 20));

    /** On which side of the road the country drives, once the position has told the country. */
    public enum Traffic { UNKNOWN, LEFT, RIGHT }

    public static final Key<Traffic> TRAFFIC = Key.choice("core.traffic", Traffic.UNKNOWN);

    private CoreKeys() {
    }
}
