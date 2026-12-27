package com.hadesvault.nexusos.map;

import com.hadesvault.nexusos.R;
import com.hadesvault.nexusos.core.FeatureModule;
import com.hadesvault.nexusos.core.Registry;
import com.hadesvault.nexusos.core.WidgetSpec;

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
