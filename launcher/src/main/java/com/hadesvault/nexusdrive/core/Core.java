/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.core;

import android.app.ActivityManager;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.util.DisplayMetrics;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.home.HomeModule;
import com.hadesvault.nexusdrive.info.InfoModule;
import com.hadesvault.nexusdrive.map.MapModule;
import com.hadesvault.nexusdrive.obd.ObdModule;

import java.util.Map;

/** The shared parts of the launcher. One object for the whole process. */
public final class Core {
    private static final long FREE_PAUSE_MS = 30000;
    private final long born = elapsed();
    private final WorkCount work = new WorkCount();
    private final Context app;
    private final CrashLog crashLog;
    private final CrashLog.Start start;
    private final Exec exec;
    private final Settings settings;
    private final ThemeControl theme;
    private final StatusBoard status = new StatusBoard();
    private final RadarNews radarNews = new RadarNews();
    private final Registry registry = new Registry(this::report);
    private final Internet internet;
    /** Main thread only. */
    private long freedAt = Long.MIN_VALUE;

    Core(Context app, CrashLog crashLog) {
        this.app = app;
        this.crashLog = crashLog;
        // First, because Android reads the file on a thread of its own in the meantime.
        this.settings = new Settings(new PrefsStore(app));
        this.start = crashLog.takeStart();
        this.exec = new Exec(new MainThread(work), e -> report("background", e));
        this.theme = new ThemeControl(settings);
        this.internet = new Internet(app, exec, registry::localAdapter, this::report);
        Https.use(internet);
    }

    void registerModules() {
        registry.attach(this);
        registry.diagnostics("work", out -> work.collect(elapsed(), out));
        registry.add("home", new HomeModule());
        registry.add("map", new MapModule());
        registry.add("info", new InfoModule());
        registry.add("obd", new ObdModule());
        Extras.add(registry, app.getResources().getStringArray(R.array.core_extras));
    }

    public static Core get(Context context) {
        return ((NexusApp) context.getApplicationContext()).core();
    }

    /** The application context. */
    public Context app() {
        return app;
    }

    /** True after repeated crashes: home then creates no widgets. */
    public boolean safeMode() {
        return start == CrashLog.Start.SAFE;
    }

    /** True when also safe mode has crashed before it was seen: home then shows only PlainPage. */
    public boolean plainStart() {
        return start == CrashLog.Start.PLAIN;
    }

    /** Before home builds its views in safe mode. Waits for the disk. */
    public void safeModeBegins() {
        crashLog.safeModeBegins();
    }

    /** After the first frame of safe mode. */
    public void safeModeSeen() {
        crashLog.safeModeSeen();
    }

    /** Makes the next start a normal one. Waits for the disk. */
    public void tryAgain() {
        crashLog.tryAgain();
    }

    public Exec exec() {
        return exec;
    }

    public Settings settings() {
        return settings;
    }

    public ThemeControl theme() {
        return theme;
    }

    public StatusBoard status() {
        return status;
    }

    /** What Radar says at the moment. Main thread only. */
    public RadarNews radarNews() {
        return radarNews;
    }

    /** What the home screen costs; for the diagnostics. */
    public WorkCount work() {
        return work;
    }

    /** When our own code has begun, on the time scale of elapsed(). */
    public long born() {
        return born;
    }

    /** Which network has internet, and when one appears. */
    public Internet internet() {
        return internet;
    }

    public Registry registry() {
        return registry;
    }

    /** Never null. Ask again each time; do not call it inside FeatureModule.register(). */
    public PositionSource position() {
        return registry.position();
    }

    /** Notes a handled fault for the diagnostics file. Any thread, returns at once. */
    public void report(String tag, Throwable t) {
        if (t instanceof OutOfMemoryError) exec.main(this::freeMemory);
        exec.io(() -> crashLog.note(WidgetState.cleanCode(tag), t));
    }

    /** Empties the caches after a lack of memory; not again and again, because they fill up by themselves. */
    private void freeMemory() {
        long now = elapsed();
        if (freedAt != Long.MIN_VALUE && now - freedAt < FREE_PAUSE_MS) return;
        freedAt = now;
        registry.trim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL);
    }

    /**
     * The part of the diagnostics that must be read on the main thread. Pass the result to diagnostics().
     * It holds no position, VIN or names of songs.
     */
    public String diagnosticsState() {
        Report r = new Report();
        r.states(registry.states());
        for (Map.Entry<String, DiagnosticsSource> e : registry.diagnostics().entrySet()) {
            r.source(e.getKey(), e.getValue());
        }
        return r.toString();
    }

    /** The whole diagnostics text. Reads a file: call it in the background. */
    public String diagnostics(String state) {
        Report r = new Report();
        r.title("app");
        r.line("version", version());
        r.line("safe_mode", safeMode() ? "yes" : plainStart() ? "plain" : "no");
        r.title("device");
        r.line("maker", Build.MANUFACTURER);
        r.line("model", Build.MODEL);
        r.line("android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        DisplayMetrics d = app.getResources().getDisplayMetrics();
        r.line("screen", d.widthPixels + "x" + d.heightPixels + " at " + d.densityDpi + " dpi");
        ActivityManager am = (ActivityManager) app.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) r.line("memory_class_mb", am.getMemoryClass());
        r.text(state);
        r.title("faults");
        r.text(crashLog.read());
        return r.toString();
    }

    /** Deletes the stored crash traces. */
    public void clearFaults() {
        exec.io(crashLog::clear);
    }

    /** Version name and code, for example "1.0.0 (1)". */
    public String version() {
        try {
            PackageInfo p = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
            return p.versionName + " (" + p.versionCode + ")";
        } catch (PackageManager.NameNotFoundException e) {
            return Units.DASH;
        }
    }

    /** Time scale of Fix.elapsedMs. */
    public static long elapsed() {
        return SystemClock.elapsedRealtime();
    }

    private static final class MainThread implements Exec.Main {
        private final Handler handler;

        MainThread(WorkCount work) {
            handler = new Handler(Looper.getMainLooper()) {
                @Override
                public void dispatchMessage(Message m) {
                    work.call();
                    super.dispatchMessage(m);
                }
            };
        }

        @Override
        public void post(Runnable r) {
            handler.post(r);
        }

        @Override
        public void postDelayed(Runnable r, long delayMs) {
            handler.postDelayed(r, delayMs);
        }

        @Override
        public void remove(Runnable r) {
            handler.removeCallbacks(r);
        }
    }
}
