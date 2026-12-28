/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.map;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.NexusActivity;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Palette;
import com.hadesvault.nexusdrive.core.PermissionQuestion;

/** The map on the full screen. */
public final class MapActivity extends NexusActivity implements MapPanel.Owner {
    private final PermissionQuestion question = new PermissionQuestion();
    private MapPanel panel;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        panel = new MapPanel(this, core(), palette(), this, this::failed);
        setContent(panel);
    }

    /** The full screen map ends; the home screen behind it goes on. */
    private void failed(Throwable fault) {
        core().report("map_screen", fault);
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        panel.show();
    }

    @Override
    protected void onStop() {
        panel.hide();
        super.onStop();
    }

    @Override
    protected void onPalette(Palette palette) {
        panel.setBackgroundColor(palette.background);
        getWindow().setStatusBarColor(palette.background);
        getWindow().setNavigationBarColor(palette.background);
        panel.theme(palette);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (question.blocked(this, permissions, results) && Launch.ownAppInfo(this)) {
            Toast.makeText(this, R.string.core_permission_blocked, Toast.LENGTH_LONG).show();
        }
        core().position().permissionChanged();
    }

    @Override
    public void setup() {
        Launch.settings(this, "map");
    }

    @Override
    public void askLocation() {
        question.ask(this, 1, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    @Override
    public void tap() {
    }

    @Override
    public boolean openApp(Intent intent) {
        return Launch.start(this, intent);
    }

    @Override
    public Runnable back() {
        return this::finish;
    }
}
