/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** Settings that more than one package reads. Home shows them in its settings. */
public final class CoreKeys {
    public static final Key<Units.Speed> SPEED_UNIT = Key.choice("core.speed_unit", Units.Speed.KMH);
    public static final Key<Units.Temperature> TEMPERATURE_UNIT =
            Key.choice("core.temperature_unit", Units.Temperature.CELSIUS);
    /** Earlier versions stored "night", "day", "lamps" or "auto" here. These are unknown now, so they read as GRAPHITE. */
    public static final Key<Theme> THEME = Key.choice("core.theme", Theme.GRAPHITE);
    // "core.accent", "core.lamp_a" and "core.lamp_b" of earlier versions are not read any more. They may still be stored: never
    // use these names for something else.

    /** On which side of the road the country drives, once the position has told the country. */
    public enum Traffic { UNKNOWN, LEFT, RIGHT }

    public static final Key<Traffic> TRAFFIC = Key.choice("core.traffic", Traffic.UNKNOWN);

    private CoreKeys() {
    }
}
