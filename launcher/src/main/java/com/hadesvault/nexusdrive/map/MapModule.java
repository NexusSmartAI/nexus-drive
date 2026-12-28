/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.WidgetSpec;

/** Entry point of this package. */
public final class MapModule implements FeatureModule {
    @Override
    public void register(Registry registry) {
        registry.widget(new WidgetSpec(WidgetSpec.MAP, R.string.map_title, R.drawable.map_icon, true, MapWidget::new));
        registry.settings(new MapSection());
        registry.cache(MapStore::trimIfUsed);
        registry.diagnostics("map", MapStore::collectIfUsed);
    }
}
