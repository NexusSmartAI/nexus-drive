/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.FeatureModule;
import com.hadesvault.nexusdrive.core.Registry;
import com.hadesvault.nexusdrive.core.WidgetSpec;

/** Registers position, speed, weather, camera, phone, now playing and the built-in Radar. */
public final class InfoModule implements FeatureModule {
    static final String CAMERA_SECTION = "camera";
    static final String PHONE_SECTION = "phone";
    static final String WEATHER_SECTION = "weather";
    static final String MEDIA_SECTION = "media";
    static final String RADAR_SECTION = "radar";

    @Override
    public void register(Registry registry) {
        GpsSource gps = new GpsSource(registry);
        registry.position(gps);
        RadarTraffic.follow(registry.core());
        registry.widget(new WidgetSpec(WidgetSpec.SPEED, R.string.info_speed_title, R.drawable.info_speed,
                SpeedWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.WEATHER, R.string.info_weather_title, R.drawable.info_sky_partly,
                WeatherWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.CAMERA, R.string.info_camera_title, R.drawable.info_camera,
                CameraWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.PHONE, R.string.info_phone_title, R.drawable.info_phone,
                PhoneWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.MEDIA, R.string.info_media_title, R.drawable.info_media,
                MediaWidget::new));
        registry.widget(new WidgetSpec(WidgetSpec.RADAR, R.string.info_radar_title, R.drawable.info_radar,
                RadarWidget::new));
        registry.settings(new CameraSection());
        registry.settings(new PhoneSection());
        registry.settings(new RadarSection());
        registry.settings(new WeatherSection());
        registry.settings(new MediaSection());
        registry.diagnostics("info", out -> {
            gps.collect(out);
            WeatherService.collect(out);
            out.flag("media_access", MediaLink.allowed(registry.core().app()));
            CameraWidget.collect(registry.core(), out);
            out.flag("phone_app_known", PhoneRules.known(registry.core().app().getPackageManager()) != null);
            out.flag("phone_app_chosen", !registry.core().settings().get(InfoKeys.PHONE_APP).isEmpty());
            out.flag("radar_other_app", RadarProcess.otherRadar(registry.core().app()) != null);
        });
    }
}
