/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** The speed that is shown, for the light on the line below it. The speed card fills it, the line reads it. Main thread only. */
public final class SpeedLight {
    private final Listeners listeners = new Listeners();
    private float speed = Float.NaN;

    /** @param metresPerSecond NaN: no speed is shown, so there is no light */
    public void set(float metresPerSecond) {
        if (Float.compare(speed, metresPerSecond) == 0) return;
        speed = metresPerSecond;
        listeners.fire();
    }

    /** In m/s, or NaN. */
    public float get() {
        return speed;
    }

    /** Calls r after each change, until cancelled. */
    public Cancel listen(Runnable r) {
        return listeners.add(r);
    }
}
