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
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import com.hadesvault.nexusdrive.R;

/** Base of all activities: colours, the picture behind everything, and room for the system bars. */
public abstract class NexusActivity extends Activity {
    private Core core;
    private Palette palette;
    private StillView still;
    private Cancel themeListener = Cancel.NONE;

    @Override
    protected void onCreate(Bundle saved) {
        core = Core.get(this);
        palette = core.theme().palette();
        setTheme(R.style.NexusDrive_Screen);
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
     * Use this instead of setContentView(): it keeps clear of bars and cut-outs. Behind the view, also below the bars, lies
     * the ground of the theme, see StillView. So the view itself has no background.
     */
    protected final void setContent(View view) {
        background(palette);
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            pad(v, insets);
            return insets;
        });
        still = new StillView(this, core.exec(), palette);
        FrameLayout all = new FrameLayout(this);
        all.addView(still, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        all.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(all);
        view.requestApplyInsets();
    }

    /** The picture behind the content. Its 0,0 is the corner of the window, not of the content. After setContent(). */
    protected final StillView still() {
        return still;
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (still != null) still.trim(level);
    }

    @Override
    protected void onDestroy() {
        if (still != null) still.close();
        super.onDestroy();
    }

    /** Also of the bars, where the player shows them. */
    @SuppressWarnings("deprecation")
    protected final void background(Palette p) {
        getWindow().setBackgroundDrawable(new ColorDrawable(p.background));
        getWindow().setStatusBarColor(p.background);
        getWindow().setNavigationBarColor(p.background);
        if (still != null) still.palette(p);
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
