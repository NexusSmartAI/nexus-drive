/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * Positions for every package. Implemented by info, which registers it with Registry.position().
 * GPS runs only while at least one listener is present, so add it in show() and cancel it in hide().
 * Main thread only.
 */
public interface PositionSource {
    /** NO_RECEIVER: the player offers no GPS to apps, and no setting can change that. */
    enum State { NO_RECEIVER, NO_PERMISSION, SWITCHED_OFF, SEARCHING, FIXED }

    interface Listener {
        /** A new position. */
        void onFix(Fix fix);

        /** Called at once on listen() and then on each change. FIXED ends when the last fix gets stale. */
        void onState(State state);
    }

    Cancel listen(Listener listener);

    /** The newest fix, which may be old, or null. */
    Fix last();

    State state();

    /** Tells the source to look at its permission again. */
    void permissionChanged();

    /** Used until info has registered the real one. */
    PositionSource NONE = new PositionSource() {
        @Override
        public Cancel listen(Listener listener) {
            listener.onState(State.SWITCHED_OFF);
            return Cancel.NONE;
        }

        @Override
        public Fix last() {
            return null;
        }

        @Override
        public State state() {
            return State.SWITCHED_OFF;
        }

        @Override
        public void permissionChanged() {
        }
    };
}
