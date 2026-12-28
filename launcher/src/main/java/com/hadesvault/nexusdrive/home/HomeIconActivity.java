/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

import com.hadesvault.nexusdrive.core.Launch;

/**
 * The app icon: opens the home screen, also while another app is still the player's home app. Shows nothing itself.
 * It is exported, so nothing from the intent that started it is ever read.
 */
public final class HomeIconActivity extends Activity {
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // As the home app we ask as the home key does; with a class name Android would make a second home screen.
        if (!HomeApps.isDefault(this)) home.setClass(this, HomeActivity.class);
        Launch.start(this, home);
        finish();
    }
}
