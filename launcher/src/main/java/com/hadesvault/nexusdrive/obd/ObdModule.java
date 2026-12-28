/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.WidgetSpec;

/** Entry point of this package. */
public final class ObdModule implements FeatureModule {
    @Override
    public void register(Registry registry) {
        registry.facts("obd", new ObdFacts(registry));
        registry.widget(new WidgetSpec(WidgetSpec.OBD, R.string.obd_app_name, R.drawable.obd_gauge, true,
                ObdWidget::new));
        registry.settings(new ObdSection());
        registry.diagnostics("obd", ObdLink::diagnose);
        registry.localAdapter(() -> {
            AdapterAddress a = ObdKeys.address(registry.core().settings());
            return a == null || a.kind != AdapterAddress.Kind.WIFI ? null : a.ip();
        });
    }
}
