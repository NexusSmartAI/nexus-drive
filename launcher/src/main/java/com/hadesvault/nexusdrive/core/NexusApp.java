/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.Application;

import com.hadesvault.nexusdrive.info.RadarKeeper;
import com.hadesvault.nexusdrive.info.RadarProcess;

/** Starts the shared parts. Everything here delays the first frame, so it does as little as possible. */
public final class NexusApp extends Application {
    /** Null in the process of Radar. */
    private Core core;

    @Override
    public void onCreate() {
        super.onCreate();
        if (RadarProcess.here()) {
            // No Core, modules or crash counter: a fault of Radar must not count as one of the home screen.
            RadarProcess.begin(this);
            return;
        }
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
        // The plain page has to come up whatever else is broken.
        if (!core.plainStart()) RadarKeeper.begin(core);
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
