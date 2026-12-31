/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

public class Activity extends ContextThemeWrapper {
    private final Window window = new screens.Glass(this);
    private Intent intent = new Intent();

    protected void onCreate(Bundle b) {
    }

    public Window getWindow() {
        return window;
    }

    public void setContentView(View v) {
        window.setContentView(v);
    }

    public void setContentView(View v, ViewGroup.LayoutParams p) {
        window.setContentView(v, p);
    }

    public Intent getIntent() {
        return intent;
    }

    public void setIntent(Intent i) {
        intent = i;
    }

    public final void runOnUiThread(Runnable r) {
        r.run();
    }

    public final Application getApplication() {
        return screens.Stage.app();
    }

    public void onBackPressed() {
    }
}
