/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import java.util.function.Supplier;

/** Describes a widget without creating it. */
public final class WidgetSpec {
    public static final String SPEED = "speed";
    public static final String MAP = "map";
    public static final String WEATHER = "weather";
    public static final String CAMERA = "camera";
    public static final String OBD = "obd";
    public static final String MEDIA = "media";
    public static final String RADAR = "radar";

    /** One of the constants above. */
    public final String id;
    public final int titleRes;
    public final int iconRes;
    /** Whether the widget makes sense in the large place. */
    public final boolean canBeLarge;
    public final Supplier<Widget> factory;

    public WidgetSpec(String id, int titleRes, int iconRes, boolean canBeLarge, Supplier<Widget> factory) {
        if (!id.matches("[a-z_]{1,20}")) throw new IllegalArgumentException("widget id");
        this.id = id;
        this.titleRes = titleRes;
        this.iconRes = iconRes;
        this.canBeLarge = canBeLarge;
        this.factory = factory;
    }
}
