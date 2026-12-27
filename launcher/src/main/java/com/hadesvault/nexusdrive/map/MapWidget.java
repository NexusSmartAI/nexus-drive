package com.hadesvault.nexusdrive.map;

import android.Manifest;
import android.content.Intent;
import android.view.View;

import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.Widget;
import com.hadesvault.nexusdrive.core.WidgetHost;
import com.hadesvault.nexusdrive.core.WidgetState;

/** The live map on the home screen. */
final class MapWidget implements Widget, MapPanel.Owner {
    private WidgetHost host;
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
        if (panel != null) panel.hide();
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

    @Override
    public Runnable back() {
        return null;
    }
}
