/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.Context;
import android.graphics.Canvas;
import android.view.SurfaceView;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Still;
import com.hadesvault.nexusdrive.core.Ui;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import screens.Stage;

/** Speed, compass and weather with values given by hand: the pretended player has neither GPS nor internet. */
public final class FrontParts {
    private FrontParts() {
    }

    /** @param step of the compass, 0 for north, clockwise in steps of 45 degrees; -1 for unknown */
    public static void speed(View home, String text, float part, int step) {
        Stage.find(home, SpeedView.class).set(text, "km/h", part, step, "");
    }

    public static View weather(Context c, Palette p, Consumer<Still> still, String kind, boolean day, String temperature, String age) {
        WeatherView v = new WeatherView(c, p);
        v.set(temperature, age, "");
        still.accept(new WeatherArt(WeatherKind.valueOf(kind), day, !age.isEmpty(), "Open-Meteo.com", Ui.sp(c, 15)));
        return v;
    }

    /** The player as it is while a song without a cover plays. */
    public static View media(Context c, Palette p, String title, String artist) {
        MediaWidget w = new MediaWidget();
        w.palette = p;
        MediaWidget.Content v = (MediaWidget.Content) w.content(c);
        v.set(title, artist, true);
        v.cover(null);
        return v;
    }

    /** Radar runs, and its own process draws this. */
    public static View radar(Context c, Palette p, BiConsumer<View, Canvas> draws) {
        RadarView v = new RadarView(c, p, state -> { }, sign -> { });
        v.show(RadarSign.LIVE);
        SurfaceView s = Stage.find(v, SurfaceView.class);
        s.other = draws;
        s.setVisibility(View.VISIBLE);
        return v;
    }

    /** The card while Radar does not run. */
    public static View radarStopped(Context c, Palette p) {
        RadarView v = new RadarView(c, p, state -> { }, sign -> { });
        v.show(RadarSign.STOPPED);
        return v;
    }

    /** One card for each kind of sky. */
    public static String[] kinds() {
        WeatherKind[] all = WeatherKind.values();
        String[] out = new String[all.length];
        for (int i = 0; i < out.length; i++) out[i] = all[i].name();
        return out;
    }
}
