package com.hadesvault.nexusos.home;

import com.hadesvault.nexusos.core.Core;
import com.hadesvault.nexusos.core.DiagnosticsSource;
import com.hadesvault.nexusos.core.FeatureModule;
import com.hadesvault.nexusos.core.Registry;
import com.hadesvault.nexusos.core.Settings;

/** Entry point of this package: settings pages, the icon cache and a few numbers for the diagnostics. */
public final class HomeModule implements FeatureModule {
    @Override
    public void register(Registry registry) {
        registry.settings(new GeneralSection());
        registry.settings(new LookSection());
        registry.settings(new WidgetsSection());
        registry.settings(new PrivacySection());
        registry.settings(new AboutSection());
        registry.cache(AppIcons::trim);
        registry.diagnostics("home", out -> collect(registry.core(), out));
    }

    private static void collect(Core core, DiagnosticsSource.Out out) {
        Settings s = core.settings();
        WidgetChoice choice = WidgetChoice.of(s, core.registry().widgets());
        out.code("large", choice.large == null ? "none" : choice.large.id);
        out.number("small_widgets", choice.small.size());
        out.number("apps", AppRepo.get(core).apps().size());
        out.number("hidden_apps", s.get(HomeKeys.HIDDEN).size());
        out.flag("dock_edited", s.get(HomeKeys.DOCK_EDITED));
        out.flag("first_run_done", s.get(HomeKeys.FIRST_RUN_DONE));
        out.flag("is_home_app", HomeApps.isDefault(core.app()));
    }
}
