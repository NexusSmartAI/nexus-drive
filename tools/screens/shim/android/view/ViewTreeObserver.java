/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import java.util.ArrayList;
import java.util.List;

public final class ViewTreeObserver {
    public interface OnDrawListener {
        void onDraw();
    }

    public final List<OnDrawListener> draws = new ArrayList<>();

    ViewTreeObserver() {
    }

    public void addOnDrawListener(OnDrawListener l) {
        draws.add(l);
    }

    public void removeOnDrawListener(OnDrawListener l) {
        draws.remove(l);
    }

    public boolean isAlive() {
        return true;
    }
}
