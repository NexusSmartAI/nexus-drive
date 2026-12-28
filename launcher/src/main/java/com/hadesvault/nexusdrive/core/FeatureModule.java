/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

/** The entry point of a package. Has a public constructor without arguments that does nothing. */
public interface FeatureModule {
    /**
     * Registers widgets, settings, diagnostics and services. Runs on every start, before the first frame and
     * also in safe mode: only create light objects here, no files, no threads, no Android services.
     */
    void register(Registry registry);
}
