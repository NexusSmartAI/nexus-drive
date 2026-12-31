/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.content.Context;

import java.lang.reflect.Proxy;

/** A hole in the window. No other process draws here, so nothing is seen of it. */
public class SurfaceView extends View {
    private final SurfaceHolder holder = (SurfaceHolder) Proxy.newProxyInstance(SurfaceHolder.class.getClassLoader(),
            new Class<?>[]{SurfaceHolder.class}, (p, method, values) -> method.getReturnType() == boolean.class ? false
                    : method.getReturnType() == int.class ? 0 : null);

    public SurfaceView(Context c) {
        super(c);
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
