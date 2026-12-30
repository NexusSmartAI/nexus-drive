/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import com.hadesvault.nexusdrive.core.Core;
import com.hadesvault.nexusdrive.core.CoreKeys;
import com.hadesvault.nexusdrive.core.DiagnosticsSource;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.Settings;
import com.hadesvault.nexusdrive.core.View360;
import com.hadesvault.nexusdrive.core.WidgetSpec;

import java.util.List;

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
        int widgets = 0;
        for (List<WidgetSpec> here : WidgetChoice.of(s, core.registry().widgets()).values()) widgets += here.size();
        out.number("widgets", widgets);
        out.flag("light_colours", !core.theme().palette().night);
        out.code("look", s.get(CoreKeys.THEME).name().toLowerCase(java.util.Locale.ROOT));
        out.flag("headlamps_known", core.theme().lampsKnown());
        out.flag("view_360_app", View360.installed(core.app()));
        out.number("apps", AppRepo.get(core).apps().size());
        out.code("internet", core.internet().state().name().toLowerCase(java.util.Locale.ROOT));
        out.code("internet_way", core.internet().way().name().toLowerCase(java.util.Locale.ROOT));
        out.number("hidden_apps", s.get(HomeKeys.HIDDEN).size());
        out.flag("dock_edited", s.get(HomeKeys.DOCK_EDITED));
        out.number("set_up_agreed", s.get(HomeKeys.SET_UP_AGREED));
        out.number("set_up_told_radar", s.get(HomeKeys.SET_UP_RADAR));
        out.flag("set_up_running", s.get(HomeKeys.SET_UP_RUNNING));
        out.flag("set_up_skipped", s.get(HomeKeys.SET_UP_SKIPPED) > 0);
        out.flag("is_home_app", HomeApps.isDefault(core.app()));
    }
}
