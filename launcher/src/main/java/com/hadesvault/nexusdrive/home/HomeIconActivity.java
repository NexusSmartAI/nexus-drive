/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.home;

import android.app.Activity;
import android.os.Bundle;

/**
 * The app icon: opens the home screen, also while another app is still the player's home app. Shows nothing itself.
 * It is exported, so nothing from the intent that started it is ever read.
 */
public final class HomeIconActivity extends Activity {
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        HomeApps.openOwn(this);
        finish();
    }
}
