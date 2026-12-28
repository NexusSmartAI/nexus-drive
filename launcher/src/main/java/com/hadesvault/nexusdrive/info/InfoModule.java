/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.WidgetSpec;

/** Registers position, speed, weather, camera, now playing and the card of NexusRadar. */
public final class InfoModule implements FeatureModule {
    static final String CAMERA_SECTION = "camera";
    static final String WEATHER_SECTION = "weather";
    static final String MEDIA_SECTION = "media";

    @Override
    public void register(Registry registry) {
        GpsSource gps = new GpsSource(registry);
        registry.position(gps);
        registry.widget(new WidgetSpec(WidgetSpec.SPEED, R.string.info_speed_title, R.drawable.info_speed, true,
                SpeedWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.WEATHER, R.string.info_weather_title, R.drawable.info_sky_partly,
                true, WeatherWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.CAMERA, R.string.info_camera_title, R.drawable.info_camera, true,
                CameraWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.MEDIA, R.string.info_media_title, R.drawable.info_media, false,
                MediaWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.RADAR, R.string.info_radar_title, R.drawable.info_radar, true,
                RadarWidget::new));
        registry.settings(new CameraSection());
        registry.settings(new WeatherSection());
        registry.settings(new MediaSection());
        registry.diagnostics("info", out -> {
            gps.collect(out);
            WeatherService.collect(out);
            out.flag("media_access", MediaLink.allowed(registry.core().app()));
            CameraWidget.collect(registry.core(), out);
            out.flag("radar_installed", RadarWidget.installed(registry.core().app()));
        });
    }
}
