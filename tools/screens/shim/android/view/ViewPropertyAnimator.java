/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.view;

import android.animation.TimeInterpolator;

public class ViewPropertyAnimator {
    private final View v;

    ViewPropertyAnimator(View v) {
        this.v = v;
    }

    public ViewPropertyAnimator alpha(float a) {
        v.setAlpha(a);
        return this;
    }

    public ViewPropertyAnimator translationX(float x) {
        v.setTranslationX(x);
        return this;
    }

    public ViewPropertyAnimator translationY(float y) {
        v.setTranslationY(y);
        return this;
    }

    public ViewPropertyAnimator scaleX(float s) {
        v.setScaleX(s);
        return this;
    }

    public ViewPropertyAnimator scaleY(float s) {
        v.setScaleY(s);
        return this;
    }

    public ViewPropertyAnimator setDuration(long ms) {
        return this;
    }

    public ViewPropertyAnimator setStartDelay(long ms) {
        return this;
    }

    public ViewPropertyAnimator setInterpolator(TimeInterpolator i) {
        return this;
    }

    public ViewPropertyAnimator withEndAction(Runnable r) {
        v.post(r);
        return this;
    }

    public void start() {
    }

    public void cancel() {
    }
}
