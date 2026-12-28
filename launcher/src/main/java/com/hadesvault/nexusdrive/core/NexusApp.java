/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Application;

/** Starts the shared parts. Everything here delays the first frame, so it does as little as possible. */
public final class NexusApp extends Application {
    private Core core;

    @Override
    public void onCreate() {
        super.onCreate();
        CrashLog log = new CrashLog(getFilesDir(), Core::elapsed);
        Thread.UncaughtExceptionHandler system = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, fault) -> {
            try {
                log.crash(thread.getName(), fault);
            } catch (Throwable ignored) {
                // Android's own handler must run in any case.
            }
            if (system != null) system.uncaughtException(thread, fault);
        });
        core = new Core(this, log);
        core.registerModules();
    }

    Core core() {
        return core;
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (core != null) core.registry().trim(level);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (core != null) core.registry().trim(TRIM_MEMORY_COMPLETE);
    }
}
