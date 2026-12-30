/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.Manifest;
import android.content.Intent;
import android.graphics.Rect;
import android.view.View;

import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.FreeWindow;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Widget;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetState;

/** The live map on the home screen. */
final class MapWidget implements Widget, MapPanel.Owner {
    /** Time for the cards to find their place after the bars have come. */
    private static final long BARS_MS = 300;

    private WidgetHost host;
    private Cancel opening = Cancel.NONE;
    private MapPanel panel;

    @Override
    public View create(WidgetHost host) {
        this.host = host;
        panel = new MapPanel(host.context(), host.core(), host.palette(), this, host);
        return panel;
    }

    @Override
    public void show() {
        panel.show();
    }

    @Override
    public void hide() {
        opening.cancel();
        if (panel != null) panel.hide();
        // Home itself has gone, so no window can lie over the card any more.
        if (host != null && !host.homeVisible()) host.keepBars(false);
    }

    @Override
    public void trim(int level) {
        // The tiles belong to MapStore, which is told through Registry.cache().
    }

    @Override
    public void destroy() {
        hide();
        panel = null;
        host = null;
    }

    @Override
    public void theme(Palette palette) {
        panel.theme(palette);
    }

    @Override
    public WidgetState state() {
        return panel == null ? WidgetState.of(WidgetState.Status.WAITING, "") : panel.state();
    }

    @Override
    public void setup() {
        if (host != null) host.openSettings("map");
    }

    @Override
    public void askLocation() {
        if (host != null) host.requestPermissions(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    @Override
    public void tap() {
        if (host != null) host.start(new Intent(host.context(), MapActivity.class));
    }

    /**
     * A window over this card where the player can do that, or else the full screen. Also the full screen when the window of
     * the 360 app has its place on home: the bars that come with a window would move all cards away from under it.
     */
    @Override
    public boolean openApp(Intent intent) {
        if (host == null) return true;
        if (host.keepsPlace() || !FreeWindow.supported(host.context())) return host.start(intent);
        // The window brings the bars of Android back; they must not push the cards away from under it.
        host.keepBars(true);
        opening.cancel();
        opening = host.core().exec().later(BARS_MS, host.guard(() -> {
            Rect place = FreeWindow.over(panel);
            if (place != null && FreeWindow.open(host.context(), intent, place)) return;
            host.keepBars(false);
            if (!host.start(intent)) setup();
        }));
        return true;
    }

    /** The window was closed, or the user has gone back to home beside it: home takes its whole room again. */
    @Override
    public void focused() {
        if (host == null) return;
        opening.cancel();
        host.keepBars(false);
    }

    @Override
    public Runnable back() {
        return null;
    }
}
