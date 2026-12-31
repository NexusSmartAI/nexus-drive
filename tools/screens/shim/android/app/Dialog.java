/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.app;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

/** What is shown last lies on top; see screens.Stage. */
public class Dialog {
    private final Context context;
    private final Window window;

    public Dialog(Context c) {
        context = c;
        window = new screens.Glass(c);
    }

    public Dialog(Context c, int theme) {
        this(c);
    }

    public final Context getContext() {
        return context;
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

    public void show() {
        screens.Stage.dialogs.add(this);
    }

    public void dismiss() {
        screens.Stage.dialogs.remove(this);
    }

    public void cancel() {
        dismiss();
    }

    public boolean isShowing() {
        return screens.Stage.dialogs.contains(this);
    }
}
