/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.Settings;

/** Entry point of this package: settings pages, the icon cache and a few numbers for the diagnostics. */
public final class HomeModule implements FeatureModule {
    @Override
    public void register(Registry registry) {
        registry.settings(new GeneralSection());
        registry.settings(new LookSection());
        registry.settings(new WidgetsSection());
        registry.settings(new InternetSection());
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
        out.code("internet", core.internet().state().name().toLowerCase(java.util.Locale.ROOT));
        out.code("internet_way", core.internet().way().name().toLowerCase(java.util.Locale.ROOT));
        out.number("hidden_apps", s.get(HomeKeys.HIDDEN).size());
        out.flag("dock_edited", s.get(HomeKeys.DOCK_EDITED));
        out.flag("first_run_done", s.get(HomeKeys.FIRST_RUN_DONE));
        out.flag("is_home_app", HomeApps.isDefault(core.app()));
    }
}
