/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

/**
 * Remembers why the direct preview has stopped and when it may try again by itself. It outlives the widget, so that
 * hiding and showing home does not become a loop of new tries. Free of Android types. Main thread only.
 */
final class CameraTrouble {
    /** A player that slept so long counts as started again. */
    static final long SLEPT_MS = 60000;
    private static final long ONLY_TAP = Long.MAX_VALUE;

    private String camera = "";
    private String code = "";
    private int tries;
    /** Counted apart: waiting for a camera that another app uses costs nothing. */
    private int waits;
    private long tryAt;
    private long sleptThen;

    /**
     * @param code    why it stopped; see CameraRules.retryPause
     * @param ranWell it had run for a while, so earlier troubles do not count any more
     * @param now     milliseconds since the start of the player; slept: how long it has slept in that time
     */
    void stopped(String camera, String code, boolean ranWell, long now, long slept) {
        if (ranWell || !camera.equals(this.camera)) clear();
        this.camera = camera;
        this.code = code;
        sleptThen = slept;
        // Driving backwards is no trouble at all.
        long pause = CameraRules.retryPause(code, code.equals("reversing") ? 1 : code.equals("busy") ? ++waits : ++tries);
        tryAt = pause < 0 ? ONLY_TAP : now + pause;
    }

    /** How long to wait before this camera may be opened: 0 for now, -1 when only a tap may do it. */
    long left(String camera, long now, long slept) {
        if (!camera.equals(this.camera) || slept - sleptThen >= SLEPT_MS) clear();
        return tryAt == ONLY_TAP ? -1 : Math.max(0, tryAt - now);
    }

    /** The camera has just been plugged in or switched on: no long pause any more. */
    void appeared(long now, long pause) {
        if (tryAt != ONLY_TAP) tryAt = Math.min(tryAt, now + pause);
    }

    /** Pictures come. How often it has failed before still counts until it has run for a while. */
    void running() {
        code = "";
        waits = 0;
        tryAt = 0;
    }

    void clear() {
        camera = "";
        tries = 0;
        running();
    }

    /** The last reason, or "" while nothing is wrong. */
    String code() {
        return code;
    }

    int tries() {
        return tries;
    }
}
