/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package screens;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

/** The window of an activity or a dialog: its background and its one view. */
public final class Glass extends Window {
    final Decor decor;
    private final WindowManager.LayoutParams place = new WindowManager.LayoutParams();

    public Glass(Context c) {
        super(c);
        decor = new Decor(c);
    }

    @Override
    public View getDecorView() {
        return decor;
    }

    @Override
    public void setContentView(View v) {
        setContentView(v, new ViewGroup.LayoutParams(-1, -1));
    }

    @Override
    public void setContentView(View v, ViewGroup.LayoutParams p) {
        decor.removeAllViews();
        decor.addView(v, p);
    }

    @Override
    public void setBackgroundDrawable(Drawable d) {
        decor.setBackground(d);
    }

    @Override
    public WindowManager.LayoutParams getAttributes() {
        return place;
    }

    @Override
    public void setLayout(int w, int h) {
        place.width = w;
        place.height = h;
    }

    @Override
    public void setGravity(int g) {
        place.gravity = g;
    }

    @Override
    public <T extends View> T findViewById(int id) {
        return null;
    }
}
