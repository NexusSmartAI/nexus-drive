/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.SettingsSection;

/** The fixed parts of a settings section of this package. */
abstract class HomeSection implements SettingsSection {
    private final String id;
    private final int titleRes;
    private final int iconRes;
    private final int order;

    HomeSection(String id, int titleRes, int iconRes, int order) {
        this.id = id;
        this.titleRes = titleRes;
        this.iconRes = iconRes;
        this.order = order;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final int titleRes() {
        return titleRes;
    }

    @Override
    public final int iconRes() {
        return iconRes;
    }

    @Override
    public final int order() {
        return order;
    }
}
