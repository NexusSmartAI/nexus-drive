/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/**
 * Takes the faults of code that Android or a shared service calls directly, so that they end in one failed card and
 * not in the end of the launcher. Main thread only.
 */
public interface Guard {
    /** The part that uses this guard does not work any more. It gets no more calls afterwards. Never throws. */
    void failed(Throwable fault);

    /** The same work, but a fault goes to failed(). */
    default Runnable guard(Runnable work) {
        return () -> {
            try {
                work.run();
            } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
                failed(e);
            }
        };
    }

    default PositionSource.Listener guard(PositionSource.Listener listener) {
        return new PositionSource.Listener() {
            @Override
            public void onFix(Fix fix) {
                try {
                    listener.onFix(fix);
                } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
                    failed(e);
                }
            }

            @Override
            public void onState(PositionSource.State state) {
                try {
                    listener.onState(state);
                } catch (RuntimeException | LinkageError | OutOfMemoryError e) {
                    failed(e);
                }
            }
        };
    }
}
