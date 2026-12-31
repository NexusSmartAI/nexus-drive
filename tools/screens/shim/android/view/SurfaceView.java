/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.content.Context;
import android.graphics.Canvas;

import java.lang.reflect.Proxy;
import java.util.function.BiConsumer;

/** A hole in the window. No other process draws here, so nothing is seen of it until a picture says what stands there. */
public class SurfaceView extends View {
    private final SurfaceHolder holder = (SurfaceHolder) Proxy.newProxyInstance(SurfaceHolder.class.getClassLoader(),
            new Class<?>[]{SurfaceHolder.class}, (p, method, values) -> method.getReturnType() == boolean.class ? false
                    : method.getReturnType() == int.class ? 0 : null);

    /** Draws in the place of the other process; null for nothing. */
    public BiConsumer<View, Canvas> other;

    public SurfaceView(Context c) {
        super(c);
    }

    @Override
    protected void onDraw(Canvas c) {
        if (other != null) other.accept(this, c);
    }

    public SurfaceHolder getHolder() {
        return holder;
    }

    public void setZOrderMediaOverlay(boolean on) {
    }

    public void setZOrderOnTop(boolean on) {
    }

    public void setSecure(boolean on) {
    }
}
