package com.hadesvault.nexusos.obd;

import com.hadesvault.nexusos.R;
import com.hadesvault.nexusos.core.FeatureModule;
import com.hadesvault.nexusos.core.Registry;
import com.hadesvault.nexusos.core.WidgetSpec;

/** Entry point of this package. */
public final class ObdModule implements FeatureModule {
    @Override
    public void register(Registry registry) {
        registry.widget(new WidgetSpec(WidgetSpec.OBD, R.string.obd_app_name, R.drawable.obd_gauge, true,
                ObdWidget::new));
        registry.settings(new ObdSection());
        registry.diagnostics("obd", ObdLink::diagnose);
    }
}
