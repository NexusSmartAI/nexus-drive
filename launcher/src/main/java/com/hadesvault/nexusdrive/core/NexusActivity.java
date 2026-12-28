/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;

import com.hadesvault.nexusdrive.R;

/**
 * Base of all activities: day or night theme, colours, and room for the system bars.
 * Each minute, while the activity is visible, it looks whether day has become night.
 */
public abstract class NexusActivity extends Activity {
    private Core core;
    private Palette palette;
    private Cancel themeListener = Cancel.NONE;
    private BroadcastReceiver clock;

    @Override
    protected void onCreate(Bundle saved) {
        core = Core.get(this);
        core.theme().refresh();
        palette = core.theme().palette();
        setTheme(palette.night ? R.style.NexusDrive_Night : R.style.NexusDrive_Day);
        super.onCreate(saved);
    }

    @Override
    protected void onStart() {
        super.onStart();
        themeListener = core.theme().listen(this::checkTheme);
        core.theme().refresh();
        checkTheme();
        watchClock();
    }

    @Override
    protected void onStop() {
        themeListener.cancel();
        if (clock != null) unregisterReceiver(clock);
        clock = null;
        super.onStop();
    }

    /** Once a minute while visible, and when the clock was set. The colours are already up to date. */
    protected void onMinute() {
    }

    /** Android sends this only while we listen, so there is no timer of our own. */
    private void watchClock() {
        clock = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                core.theme().refresh();
                onMinute();
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(clock, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(clock, f);
    }

    protected final Core core() {
        return core;
    }

    /** The colours this activity was drawn with. */
    protected final Palette palette() {
        return palette;
    }

    /** The colours have changed. Default: create the activity again. Home overrides this to keep its widgets. */
    protected void onPalette(Palette palette) {
        recreate();
    }

    /** Use this instead of setContentView(): it sets the background and keeps clear of bars and cut-outs. */
    protected final void setContent(View view) {
        view.setBackgroundColor(palette.background);
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            pad(v, insets);
            return insets;
        });
        setContentView(view);
        view.requestApplyInsets();
    }

    private void checkTheme() {
        Palette now = core.theme().palette();
        if (now == palette) return;
        palette = now;
        onPalette(now);
    }

    @SuppressWarnings("deprecation")
    private static void pad(View v, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
        } else {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        }
    }
}
