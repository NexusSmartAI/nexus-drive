/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;

import com.hadesvault.nexusdrive.R;

/** Base of all activities: dark or light theme, colours, and room for the system bars. */
public abstract class NexusActivity extends Activity {
    private Core core;
    private Palette palette;
    private Cancel themeListener = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        core = Core.get(this);
        palette = core.theme().palette();
        setTheme(palette.night ? R.style.NexusDrive_Night : R.style.NexusDrive_Day);
        super.onCreate(saved);
    }

    @Override
    protected void onStart() {
        super.onStart();
        themeListener = core.theme().listen(this::checkTheme);
        checkTheme();
    }

    @Override
    protected void onStop() {
        themeListener.cancel();
        super.onStop();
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

    /**
     * Use this instead of setContentView(): it keeps clear of bars and cut-outs. The background belongs to the window, so
     * that it is painted only once.
     */
    protected final void setContent(View view) {
        background(palette);
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            pad(v, insets);
            return insets;
        });
        setContentView(view);
        view.requestApplyInsets();
    }

    protected final void background(Palette p) {
        getWindow().setBackgroundDrawable(new ColorDrawable(p.background));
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
